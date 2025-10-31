package com.deokhugam.backend.storage.impl;

import com.deokhugam.backend.storage.FileStorage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("prod")
public class FileStorageS3 implements FileStorage {

    private final S3Client s3Client;

    @Value("${aws.s3.bucket}")
    private String bucketName;

    @Value("${aws.s3.prefix:uploads}")
    private String prefix;

    @Value("${aws.region}")
    private String region;

    @Override
    public String saveAttachFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("빈 파일은 저장할 수 없습니다");
        }
        String originalName = file.getOriginalFilename();
        String ext = (originalName != null && originalName.contains(".")) ?
                originalName.substring(originalName.lastIndexOf('.')) : "";
        String renamed = UUID.randomUUID().toString() + ext;
        String key = String.format("%s/attachments/%s", prefix, renamed);

        try {
            PutObjectRequest putReq = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .contentType(file.getContentType())
                    .build();
            s3Client.putObject(putReq, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        } catch (IOException e) {
            throw new RuntimeException("S3 업로드 실패: " + key, e);
        }

        log.info("첨부파일 업로드 완료: {}", key);
        return renamed; // 저장된 파일명(리네임)만 반환
    }

    @Override
    public void deleteAttachmentBySavedName(String savedFileName) {
        if (savedFileName == null || savedFileName.isBlank()) return;
        String key = String.format("%s/attachments/%s", prefix, savedFileName);
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build());
            log.info("첨부파일 삭제 완료: {}", key);
        } catch (Exception e) {
            log.warn("S3 삭제 실패(무시 가능): {}", key, e);
        }
    }

    @Override
    public String getAttachFileUrl(String filename) {
        // 공개 버킷 정적 URL (프리사인드 아님, 요구사항: 썸네일 URL만 사용)
        return String.format("https://%s.s3.%s.amazonaws.com/%s/attachments/%s",
                bucketName, region, prefix, filename);
    }
}
