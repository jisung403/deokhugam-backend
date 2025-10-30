package com.deokhugam.backend.integration.naver; // 네이버 연동 구현 패키지 선언

import com.deokhugam.backend.dto.book.NaverBookDto; // DTO 임포트
import org.springframework.beans.factory.annotation.Value; // 설정값 주입 임포트
import org.springframework.stereotype.Component; // 컴포넌트 임포트
import org.springframework.web.reactive.function.client.WebClient; // WebClient 임포트
import reactor.core.publisher.Mono; // 리액터 Mono 임포트
import java.time.LocalDate; // 날짜 타입 임포트

@Component // 스프링 빈으로 등록
public class NaverBookClientImpl implements NaverBookClient { // 인터페이스 구현 클래스

    private final WebClient naverWebClient; // 네이버 요청용 WebClient 보관
    private final WebClient genericWebClient; // 절대 URL(썸네일) 다운로드용 WebClient 보관
    private final String clientId; // 네이버 Client ID 값 보관
    private final String clientSecret; // 네이버 Client Secret 값 보관
    private final boolean downloadThumbnail; // 썸네일 바이트 다운로드 여부 플래그

    public NaverBookClientImpl( // 생성자 주입
                                WebClient naverWebClient, // 네이버 WebClient 주입
                                WebClient genericWebClient, // 범용 WebClient 주입
                                @Value("${app.external.naver.client-id}") String clientId, // Client ID 주입
                                @Value("${app.external.naver.client-secret}") String clientSecret, // Client Secret 주입
                                @Value("${app.external.naver.download-thumbnail:true}") boolean downloadThumbnail // 기본 true
    ) {
        this.naverWebClient = naverWebClient; // 필드에 대입
        this.genericWebClient = genericWebClient; // 필드에 대입
        this.clientId = clientId; // 필드에 대입
        this.clientSecret = clientSecret; // 필드에 대입
        this.downloadThumbnail = downloadThumbnail; // 필드에 대입
    }

    @Override // 인터페이스 메서드 구현
    public NaverBookDto findByIsbn(String rawIsbn) { // ISBN으로 도서 검색
        String isbn = normalizeIsbn(rawIsbn); // 하이픈 제거/트림 등 정규화
        if (isbn == null) { // 유효하지 않으면
            throw new IllegalArgumentException("유효하지 않은 ISBN입니다."); // 400 에러 유발
        }

        NaverSearchResponse body = naverWebClient.get() // GET 요청 시작
                .uri(uri -> uri.path("/book.json") // /v1/search/book.json
                        .queryParam("query", isbn) // query 파라미터로 ISBN 전달
                        .queryParam("display", 1) // 1건만
                        .build()) // URI 빌드
                .header("X-Naver-Client-Id", clientId) // 인증 헤더: Client Id
                .header("X-Naver-Client-Secret", clientSecret) // 인증 헤더: Client Secret
                .retrieve() // 응답 수신
                .bodyToMono(NaverSearchResponse.class) // 응답 바디를 내부 DTO로 변환
                .block(); // 동기 블록

        if (body == null || body.items == null || body.items.length == 0) { // 검색 결과 없음
            throw new IllegalStateException("해당 ISBN의 도서가 없습니다."); // 404 매핑 권장
        }

        Item item = body.items[0]; // 첫 번째 결과 사용
        String title = stripTags(item.title); // 타이틀 태그 제거
        String author = item.author; // 저자 문자열
        String description = stripTags(item.description); // 설명 태그 제거
        String publisher = item.publisher; // 출판사
        LocalDate publishedDate = parseDate(item.pubdate); // yyyyMMdd → LocalDate
        byte[] thumbnailImage = null; // 썸네일 바이트 배열 기본 null

        if (downloadThumbnail && item.image != null && !item.image.isBlank()) { // 이미지 URL이 있으면
            try { // 다운로드 시도
                thumbnailImage = genericWebClient.get() // 절대 URL로 GET
                        .uri(item.image) // 이미지 절대 URL
                        .retrieve() // 수신
                        .bodyToMono(byte[].class) // 바이트 배열로
                        .block(); // 동기 블록
            } catch (Exception ignored) { // 실패 시
                thumbnailImage = null; // 썸네일 없이 진행
            }
        }

        return new NaverBookDto( // NaverBookDto 생성
                title, // 제목
                author, // 저자
                description, // 설명
                publisher, // 출판사
                publishedDate, // 출간일
                isbn, // 정규화된 ISBN
                thumbnailImage // 썸네일 바이트 배열(없을 수 있음)
        ); // DTO 반환
    }

    private String normalizeIsbn(String raw) { // ISBN 정규화 유틸
        if (raw == null) return null; // null 처리
        String d = raw.replaceAll("-", "").trim(); // 하이픈 제거 + 트림
        return d.isEmpty() ? null : d; // 빈 문자열이면 null
    }

    private String stripTags(String s) { // HTML 태그 제거 유틸
        if (s == null) return null; // null 처리
        return s.replaceAll("<.*?>", ""); // 간단 정규식으로 태그 제거
    }

    private LocalDate parseDate(String yyyyMMdd) { // yyyyMMdd → LocalDate
        try { // 파싱 시도
            if (yyyyMMdd == null || yyyyMMdd.length() != 8) return null; // 형식 확인
            int y = Integer.parseInt(yyyyMMdd.substring(0, 4)); // 연도
            int m = Integer.parseInt(yyyyMMdd.substring(4, 6)); // 월
            int d = Integer.parseInt(yyyyMMdd.substring(6, 8)); // 일
            return LocalDate.of(y, m, d); // LocalDate 생성
        } catch (Exception e) { // 실패 시
            return null; // null 반환
        }
    }

    // 네이버 검색 응답용 내부 DTO들
    static class NaverSearchResponse { // 루트 응답
        public int total; // 총 개수
        public Item[] items; // 결과 배열
    }

    static class Item { // 항목
        public String title; // 제목(태그 포함 가능)
        public String author; // 저자
        public String description; // 설명(태그 포함 가능)
        public String publisher; // 출판사
        public String pubdate; // 출간일(yyyyMMdd)
        public String image; // 썸네일 절대 URL
        public String link; // 상세 링크(옵션)
    }
}
