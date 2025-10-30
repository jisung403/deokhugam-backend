package com.deokhugam.backend.config; // 설정 클래스 패키지 선언

import org.springframework.beans.factory.annotation.Value; // 설정값 주입 임포트
import org.springframework.context.annotation.Bean; // @Bean 임포트
import org.springframework.context.annotation.Configuration; // @Configuration 임포트
import org.springframework.http.client.reactive.ReactorClientHttpConnector; // Netty 커넥터 임포트
import org.springframework.web.reactive.function.client.ExchangeStrategies; // 메시지 전략 임포트
import org.springframework.web.reactive.function.client.WebClient; // WebClient 임포트
import reactor.netty.http.client.HttpClient; // Netty HttpClient 임포트
import java.time.Duration; // Duration 임포트

@Configuration // 스프링 설정 클래스 애노테이션
public class ExternalApiConfig { // 외부 API 호출용 WebClient 구성 클래스

    @Value("${app.external.naver.base-url}") // 네이버 베이스 URL 주입
    private String naverBaseUrl; // 네이버 베이스 URL 보관 필드

    @Bean // 공통 HttpClient 빈 등록
    public HttpClient httpClient() { // 타임아웃 등을 설정한 Netty HttpClient 생성
        return HttpClient.create() // 기본 클라이언트 생성
                .responseTimeout(Duration.ofSeconds(5)); // 응답 타임아웃 5초
    }

    @Bean // 네이버 전용 WebClient 빈 등록
    public WebClient naverWebClient(HttpClient httpClient) { // 공통 HttpClient를 주입받아 구성
        return WebClient.builder() // 빌더 시작
                .baseUrl(naverBaseUrl) // 베이스 URL 지정
                .clientConnector(new ReactorClientHttpConnector(httpClient)) // Netty 커넥터 적용
                .exchangeStrategies(ExchangeStrategies.builder() // 메시지 전략 구성
                        .codecs(c -> c.defaultCodecs().maxInMemorySize(2 * 1024 * 1024)) // 최대 2MB
                        .build())
                .build(); // WebClient 생성
    }

    @Bean // 범용 WebClient (절대 URL 요청용) 빈 등록
    public WebClient genericWebClient(HttpClient httpClient) { // 이미지 등 절대 URL 접근 용
        return WebClient.builder() // 빌더 시작
                .clientConnector(new ReactorClientHttpConnector(httpClient)) // 공통 커넥터
                .exchangeStrategies(ExchangeStrategies.builder() // 전략 구성
                        .codecs(c -> c.defaultCodecs().maxInMemorySize(5 * 1024 * 1024)) // 최대 5MB
                        .build())
                .build(); // 베이스 URL 없이 생성
    }
}
