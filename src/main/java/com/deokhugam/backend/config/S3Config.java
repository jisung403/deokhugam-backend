package com.deokhugam.backend.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

@Configuration // 스프링 설정 클래스임을 나타냄
@Profile("prod") // prod 프로필에서만 활성화되도록 지정
public class S3Config {

    @Value("${aws.region}") // AWS 리전을 yml/ENV에서 주입 받음 (예: ap-northeast-2)
    private String region;

    @Bean // S3Client 빈 등록
    public S3Client s3Client() {
        // DefaultCredentialsProvider: ENV, 시스템 프로퍼티, EC2/ECS Role 등 표준 경로를 자동으로 탐색
        return S3Client.builder() // 빌더 패턴 시작
                .region(Region.of(region)) // 리전 적용
                .credentialsProvider(DefaultCredentialsProvider.create()) // 기본 자격증명 공급자 사용(운영 표준)
                .build(); // S3Client 인스턴스 생성
    }
}
