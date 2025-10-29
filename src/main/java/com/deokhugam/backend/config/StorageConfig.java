package com.deokhugam.backend.config; // 설정 클래스 패키지

import com.deokhugam.backend.storage.StoragePort; // 스토리지 포트 임포트
import org.springframework.context.annotation.Bean; // @Bean 임포트
import org.springframework.context.annotation.Configuration; // @Configuration 임포트
import org.springframework.context.annotation.Profile; // @Profile 임포트
import org.springframework.web.multipart.MultipartFile; // 타입 의존성(스텁 예시용)

// ⚠️ 주의: 아래 스텁/운영 구현은 익명 클래스로 간단히 예시했습니다.
// 실제 S3 로직이 있으면 해당 구현 클래스를 new 해서 반환하세요.

@Configuration // 스프링 설정으로 등록
public class StorageConfig { // 스토리지 빈 구성 클래스 시작

    @Bean // 빈 등록
    @Profile({"dev"}) // 로컬/H2 테스트에서만 활성화
    public StoragePort localStoragePort() { // 로컬/테스트용 스텁 StoragePort 빈 제공
        return new StoragePort() { // 인터페이스 익명 구현체 생성
            @Override
            public String uploadImage(MultipartFile file, String prefix) { // 업로드 메서드 구현
                String name = (file != null && file.getOriginalFilename() != null)
                        ? file.getOriginalFilename() : "image"; // 파일명 안전 추출
                return "https://example.local/" + prefix + "/" + name; // 가짜 공개 URL 반환
            }
        };
    }

    @Bean // 빈 등록
    @Profile({"prod"}) // 개발/운영에서만 활성화
    public StoragePort s3StoragePort() { // S3용 StoragePort 빈 제공
        return new StoragePort() { // 실제론 S3 구현 클래스를 반환하세요
            @Override
            public String uploadImage(MultipartFile file, String prefix) { // 업로드 메서드 구현
                // TODO: S3 putObject 또는 Presigned URL 기반 업로드 로직 연결
                return "https://your-bucket.s3.amazonaws.com/" + prefix + "/generated-key"; // 예시 URL
            }
        };
    }
}
