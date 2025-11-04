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
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
@Profile("prod")
public class FileStorageS3 implements FileStorage {

    private final S3Client s3Client;

    // ✅ YML 구조에 맞게 cloud.aws.* 경로로 수정
    @Value("${cloud.aws.s3.bucket}")
    private String bucketName;

    @Value("${cloud.aws.s3.prefix:uploads}")
    private String prefix;

    @Value("${cloud.aws.region.static}")
    private String region;

    @Override
    public String saveAttachFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("빈 파일은 저장할 수 없습니다");
        }

        String originalName = file.getOriginalFilename();
        String ext = (originalName != null && originalName.contains("."))
                ? originalName.substring(originalName.lastIndexOf('.'))
                : "";

        String renamed = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss")
                .format(LocalDateTime.now())
                + "_" + UUID.randomUUID().toString().substring(0, 8)
                + ext;

        // ✅ flatKey로 단순화하여 DB 저장 시 관리 쉬움
        String key = flatKey(renamed);

        String contentType = Optional.ofNullable(file.getContentType())
                .orElse("application/octet-stream");

        PutObjectRequest putReq = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .contentType(contentType)
                .cacheControl("public, max-age=31536000, immutable")
                .build();

        try {
            s3Client.putObject(putReq, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
            log.info("첨부파일 업로드 완료: bucket={}, key={}", bucketName, key);
        } catch (S3Exception e) {
            log.error("S3 업로드 실패: key={}, code={}, requestId={}", key,
                    e.awsErrorDetails().errorCode(), e.requestId(), e);
            throw new RuntimeException("파일 업로드에 실패했습니다.");
        } catch (IOException e) {
            log.error("업로드 스트림 처리 실패: key={}", key, e);
            throw new RuntimeException("파일 읽기 중 오류가 발생했습니다.");
        }

        return renamed;
    }

    @Override
    public void deleteAttachmentBySavedName(String savedFileName) {
        if (savedFileName == null || savedFileName.isBlank()) return;

        String key = flatKey(savedFileName);

        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .build());
            log.info("첨부파일 삭제 완료: bucket={}, key={}", bucketName, key);
        } catch (Exception e) {
            log.warn("S3 삭제 실패(무시 가능): bucket={}, key={}", bucketName, key, e);
        }
    }

    @Override
    public String getAttachFileUrl(String filename) {
        String enc = URLEncoder.encode(filename, StandardCharsets.UTF_8);
        return String.format("https://%s.s3.%s.amazonaws.com/%s/attachments/%s",
                bucketName, region, prefix, enc);
    }

    private String flatKey(String renamed) {
        return String.format("%s/attachments/%s", prefix, renamed);
    }
}
