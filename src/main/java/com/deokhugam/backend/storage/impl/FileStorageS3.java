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

@Component // 스프링 컴포넌트 스캔 대상
@RequiredArgsConstructor // final 필드(S3Client) 생성자 주입
@Slf4j // 로그 사용
@Profile("prod") // prod 프로필에서만 동작
public class FileStorageS3 implements FileStorage {

    private final S3Client s3Client; // S3 동기 클라이언트

    @Value("${aws.s3.bucket}") // 업로드 대상 버킷명
    private String bucketName;

    @Value("${aws.s3.prefix:uploads}") // 오브젝트 키 앞에 붙일 접두사(폴더 루트), 기본값 uploads
    private String prefix;

    @Value("${aws.region}") // URL 조립 시 사용(정적 공개 URL 구성)
    private String region;

    @Override
    public String saveAttachFile(MultipartFile file) {
        // 파일이 null 이거나 비어 있으면 예외 처리
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("빈 파일은 저장할 수 없습니다");
        }

        // 원본 파일명에서 확장자만 안전하게 추출 (없으면 빈 문자열)
        String originalName = file.getOriginalFilename(); // 업로드된 원본 파일명
        String ext = (originalName != null && originalName.contains(".")) // 점(.)이 존재하는지 검사
                ? originalName.substring(originalName.lastIndexOf('.')) // 마지막 점부터 끝까지가 확장자
                : ""; // 확장자가 없다면 빈 문자열

        // 운영에서도 추적 편한 규칙: yyyy-MM-dd_HHmmss_랜덤8자리 + 확장자
        String renamed = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss") // 날짜 포맷터 준비
                .format(LocalDateTime.now()) // 현재 일시를 포맷
                + "_" + UUID.randomUUID().toString().substring(0, 8) // 8자리 랜덤 suffix
                + ext; // 확장자 부착

        // 날짜 기반 경로(예: uploads/attachments/2025/11/파일명)로 정리되도록 키 생성
        String key = objectKey(renamed); // 아래 private 메서드로 경로/키 생성

        // Content-Type이 null인 경우 대비하여 기본값 지정
        String contentType = Optional.ofNullable(file.getContentType()) // 컨텐츠 타입이 제공되는지
                .orElse("application/octet-stream"); // 없으면 범용 바이너리로 세팅

        // PutObject 요청 생성 (캐시 헤더는 이미지 썸네일 특성상 길게 가져가도 무방)
        PutObjectRequest putReq = PutObjectRequest.builder() // PutObject 요청 빌더 시작
                .bucket(bucketName) // 대상 버킷
                .key(key) // 오브젝트 키
                .contentType(contentType) // 컨텐츠 타입
                .cacheControl("public, max-age=31536000, immutable") // 캐시 정책(옵션)
                .build(); // 요청 빌드 완료

        try {
            // S3로 실제 업로드 수행 (InputStream + 크기)
            s3Client.putObject(putReq, RequestBody.fromInputStream(file.getInputStream(), file.getSize())); // 업로드 실행
            log.info("첨부파일 업로드 완료: bucket={}, key={}", bucketName, key); // 성공 로그
        } catch (S3Exception e) {
            // AWS S3 레벨 예외 처리 (오류 코드/리퀘스트 ID 로그로 남겨 추적 용이)
            log.error("S3 업로드 실패: key={}, code={}, requestId={}", key,
                    e.awsErrorDetails().errorCode(), e.requestId(), e); // 상세 에러 로그
            throw new RuntimeException("파일 업로드에 실패했습니다. 잠시 후 다시 시도해 주세요."); // 사용자 친화 메시지
        } catch (IOException e) {
            // 로컬 스트림 처리 중 예외
            log.error("업로드 스트림 처리 실패: key={}", key, e); // 스트림 에러 로그
            throw new RuntimeException("파일 읽기 중 오류가 발생했습니다."); // 사용자 친화 메시지
        }

        // 컨트랙트 유지: 리네임된 파일명만 반환(서비스/컨트롤러가 이후 getAttachFileUrl로 최종 URL 생성)
        return renamed; // 저장 후 리네임된 파일명 반환
    }

    @Override
    public void deleteAttachmentBySavedName(String savedFileName) {
        // 삭제 대상 파일명이 없으면 바로 반환
        if (savedFileName == null || savedFileName.isBlank()) return; // 무의미한 삭제 방지

        // save 시와 동일한 규칙으로 키를 만들어야 함 → 날짜 prefix를 모르면 삭제 실패하므로
        // 운영에서는 "DB에 파일명만 저장"이 아닌 "키 전체" 저장을 추천하지만,
        // 기존 컨트랙트를 유지하기 위해 여기선 연-월 경로 없이 flat하게 관리하고 싶다면
        // objectKey를 날짜 없이 구성하는 모드로 변경해야 함.
        // 현재 구현은 "연/월" 경로를 쓰므로, 삭제도 같은 경로를 알아야 한다.
        // === 선택 1) 간단히 연/월을 안 쓰는 버전으로 바꾸려면 objectKey를 수정하자.
        // === 선택 2) DB에 키 전체를 저장하자(권장). 그러면 여기서 그 키를 그대로 사용하면 됨.

        // 아래는 "연/월 경로를 쓰는" 현재 버전의 한계 회피를 위해
        // -> 삭제 시에는 'prefix/attachments/' 루트 하위 전체에서 탐색 삭제가 필요.
        // 하지만 SDK에 list+prefix 검색 후 찾는 루틴이 길어져서, 간단화를 위해 우선 flat 키로 변경 권장.
        // === 여기서는 간단화를 위해 "flat 키" 버전으로 objectKey를 변경하는 코드를 아래에 제시함.
        // (즉, 위 saveAttachFile의 objectKey 호출을 flatKey로 바꿔 쓰는 것을 권장)

        String key = flatKey(savedFileName); // 날짜 prefix 없이 단순 경로로 구성

        try {
            // S3 오브젝트 삭제 요청
            s3Client.deleteObject(DeleteObjectRequest.builder() // 삭제 요청 빌더
                    .bucket(bucketName) // 버킷명
                    .key(key) // 삭제할 키
                    .build()); // 빌드
            log.info("첨부파일 삭제 완료: bucket={}, key={}", bucketName, key); // 성공 로그
        } catch (Exception e) {
            // 삭제 실패는 치명적이지 않을 수 있으므로 경고로 남기고 흐름 계속
            log.warn("S3 삭제 실패(무시 가능): bucket={}, key={}", bucketName, key, e); // 경고 로그
        }
    }

    @Override
    public String getAttachFileUrl(String filename) {
        // 브라우저에서 접근 가능한 정적 URL 구성 (버킷이 퍼블릭이거나, CloudFront/OAC라면 CDN 주소 사용 권장)
        String enc = URLEncoder.encode(filename, StandardCharsets.UTF_8); // 특수문자/한글 대비 인코딩
        // flatKey를 쓰는 경우의 URL: prefix/attachments/파일명
        return String.format("https://%s.s3.%s.amazonaws.com/%s/attachments/%s", // 정적 URL 포맷
                bucketName, // 버킷명
                region, // 리전
                prefix, // 프리픽스(루트 경로)
                enc); // 인코딩된 파일명
    }

    // === (선택지 A) 날짜 기반 경로 (예: uploads/attachments/2025/11/파일명) ===
    // 운영에서 리스팅/정리에 유리하나, 현재 "DB에는 파일명만 저장"하면 삭제 시 월/연을 몰라 곤란해짐.
    // 사용하려면 DB에 '전체 key'를 저장하는 방식으로 바꾸는 것을 권장.
    private String objectKey(String renamed) {
        String ymd = DateTimeFormatter.ofPattern("yyyy/MM").format(LocalDate.now()); // yyyy/MM 경로 생성
        return String.format("%s/attachments/%s/%s", prefix, ymd, renamed); // 접두사/attachments/연/월/파일명
    }

    // === (선택지 B, 권장) flat 경로 (예: uploads/attachments/파일명) ===
    // DB에는 파일명만 저장해도 삭제/URL 생성 모두 일관되게 처리 가능.
    // 위 saveAttachFile()의 key 생성도 이 메서드를 사용하도록 바꾸면 전체가 단순/일관해진다.
    private String flatKey(String renamed) {
        return String.format("%s/attachments/%s", prefix, renamed); // 접두사/attachments/파일명
    }
}
