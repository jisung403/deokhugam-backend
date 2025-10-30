package com.deokhugam.backend.integration.naver; // 네이버 연동 구현 패키지 선언

import com.deokhugam.backend.dto.book.NaverBookDto; // 응답 DTO 임포트
import org.springframework.beans.factory.annotation.Qualifier; // 특정 빈 주입을 위한 @Qualifier 임포트
import org.springframework.beans.factory.annotation.Value; // 설정값 주입 애노테이션 임포트
import org.springframework.http.HttpStatus; // HTTP 상태 코드 상수 임포트
import org.springframework.stereotype.Component; // 스프링 컴포넌트 임포트
import org.springframework.web.reactive.function.client.WebClient; // WebClient 임포트
import org.springframework.web.reactive.function.client.WebClientResponseException; // WebClient 예외 임포트
import reactor.core.publisher.Mono;
import java.time.LocalDate; // LocalDate 임포트
import java.util.Objects; // Objects 유틸 임포트

@Component // 스프링 빈 등록
public class NaverBookClientImpl implements NaverBookClient { // 네이버 도서 검색 클라이언트 구현 시작

    private final WebClient naverWebClient; // 네이버 API 전용 WebClient 필드
    private final WebClient genericWebClient; // 절대 URL(이미지) 다운로드용 WebClient 필드
    private final String clientId; // 네이버 Client ID 보관
    private final String clientSecret; // 네이버 Client Secret 보관
    private final boolean downloadThumbnail; // 썸네일 바이트 다운로드 여부 플래그

    public NaverBookClientImpl( // 생성자 시작
                                @Qualifier("naverWebClient") WebClient naverWebClient, // 설정 클래스에서 이름으로 주입
                                @Qualifier("genericWebClient") WebClient genericWebClient, // 절대 URL 전용 WebClient 주입
                                @Value("${app.external.naver.client-id}") String clientId, // 설정값 주입: Client ID
                                @Value("${app.external.naver.client-secret}") String clientSecret, // 설정값 주입: Client Secret
                                @Value("${app.external.naver.download-thumbnail:true}") boolean downloadThumbnail // 설정값 주입: 썸네일 다운로드 여부
    ) { // 생성자 본문 시작
        this.naverWebClient = Objects.requireNonNull(naverWebClient); // 널 가드 후 대입
        this.genericWebClient = Objects.requireNonNull(genericWebClient); // 널 가드 후 대입
        this.clientId = Objects.requireNonNull(clientId); // 널 가드 후 대입
        this.clientSecret = Objects.requireNonNull(clientSecret); // 널 가드 후 대입
        this.downloadThumbnail = downloadThumbnail; // 불리언 값 대입
    } // 생성자 끝

    @Override // 인터페이스 구현 표시
    public NaverBookDto findByIsbn(String rawIsbn) { // ISBN으로 도서 정보를 조회하는 메서드 시작
        String isbn = normalizeIsbn(rawIsbn); // ISBN 정규화(하이픈 제거/트림)
        if (isbn == null) { // 정규화 결과가 유효하지 않으면
            throw new IllegalArgumentException("유효하지 않은 ISBN입니다."); // 400 매핑 대상 예외 발생
        }

        NaverSearchResponse body; // 응답 본문을 담을 변수 선언
        try { // 예외 처리 블록 시작
            body = naverWebClient.get() // GET 요청 빌드 시작
                    .uri(uri -> uri.path("/book.json") // /v1/search/book.json 경로 지정
                            .queryParam("query", isbn) // query 파라미터에 ISBN 전달
                            .queryParam("display", 1) // 1건만 조회
                            .build()) // URI 빌드
                    .header("X-Naver-Client-Id", clientId) // 인증 헤더: Client ID
                    .header("X-Naver-Client-Secret", clientSecret) // 인증 헤더: Client Secret
                    .retrieve() // 응답 수신 준비
                    .onStatus(status -> status.is4xxClientError(),   // 4xx 에러 처리
                            resp -> resp.createException().flatMap(Mono::error))
                    .onStatus(status -> status.is5xxServerError(),   // 5xx 에러 처리
                            resp -> resp.createException().flatMap(Mono::error))
                    .bodyToMono(NaverSearchResponse.class) // 바디를 DTO로 변환
                    .block(); // 동기 블로킹으로 결과 획득
        } catch (WebClientResponseException e) { // 원격 HTTP 오류를 잡아
            throw new IllegalStateException("네이버 도서 API 호출 실패: " + e.getStatusCode(), e); // 의미있는 메시지로 감싸 재던짐
        } catch (Exception e) { // 기타 예외 처리
            throw new IllegalStateException("네이버 도서 API 호출 중 알 수 없는 오류가 발생했습니다.", e); // 일반 예외 메시지
        } // 예외 처리 블록 끝

        if (body == null || body.items == null || body.items.length == 0) { // 결과가 비었으면
            throw new IllegalStateException("해당 ISBN의 도서가 없습니다."); // 404 매핑 권장 메시지로 예외
        }

        NaverBookItem item = body.items[0]; // 첫 번째 결과 사용
        String title = stripTags(item.title); // 제목의 HTML 태그 제거
        String author = item.author; // 저자 문자열 그대로 사용
        String description = stripTags(item.description); // 설명의 HTML 태그 제거
        String publisher = item.publisher; // 출판사 문자열
        LocalDate publishedDate = parseDate(item.pubdate); // yyyyMMdd → LocalDate 파싱

        byte[] thumbnailImage = null; // 썸네일 바이트 기본 null
        if (downloadThumbnail && item.image != null && !item.image.isBlank()) { // 다운로드 옵션이 켜져 있고 URL이 있으면
            try { // 다운로드 시도
                thumbnailImage = genericWebClient.get() // GET 요청 생성
                        .uri(item.image) // 절대 URL 지정
                        .retrieve() // 응답 수신
                        .bodyToMono(byte[].class) // 바이트 배열로 변환
                        .block(); // 동기 블로킹으로 결과 획득
            } catch (Exception ignored) { // 실패 시
                thumbnailImage = null; // 썸네일 없이 계속 진행
            } // 썸네일 다운로드 예외 무시
        } // 썸네일 분기 끝

        return new NaverBookDto( // 최종 응답 DTO 생성
                title, // 제목
                author, // 저자
                description, // 설명
                publisher, // 출판사
                publishedDate, // 출간일
                isbn, // 정규화된 ISBN
                thumbnailImage // 썸네일 바이트(없으면 null)
        ); // DTO 반환
    } // findByIsbn 메서드 끝

    private String normalizeIsbn(String raw) { // ISBN 정규화 유틸 시작
        if (raw == null) return null; // null이면 null 반환
        String d = raw.replace("-", "").trim(); // 하이픈 제거 후 좌우 공백 제거
        return d.isEmpty() ? null : d; // 빈 문자열이면 null, 아니면 값 반환
    } // normalizeIsbn 끝

    private String stripTags(String s) { // HTML 태그 제거 유틸 시작
        if (s == null) return null; // null 가드
        return s.replaceAll("<.*?>", ""); // 간단 정규식으로 태그 제거
    } // stripTags 끝

    private LocalDate parseDate(String yyyymmdd) { // yyyyMMdd를 LocalDate로 변환하는 유틸 시작
        try { // 파싱 시도
            if (yyyymmdd == null || yyyymmdd.length() != 8) return null; // 길이 검증 실패 시 null
            int y = Integer.parseInt(yyyymmdd.substring(0, 4)); // 연 추출
            int m = Integer.parseInt(yyyymmdd.substring(4, 6)); // 월 추출
            int d = Integer.parseInt(yyyymmdd.substring(6, 8)); // 일 추출
            return LocalDate.of(y, m, d); // LocalDate 생성해 반환
        } catch (Exception e) { // 예외 발생 시
            return null; // null 반환(출간일 미상 처리)
        } // try-catch 끝
    } // parseDate 끝
} // 클래스 끝
