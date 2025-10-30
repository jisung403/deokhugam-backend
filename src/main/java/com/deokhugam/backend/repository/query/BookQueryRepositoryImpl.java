package com.deokhugam.backend.repository.query;

import com.deokhugam.backend.dto.book.BookDto;
import com.deokhugam.backend.dto.cursor.CursorPageResponseBookDto;
import com.deokhugam.backend.entity.Book;
import com.deokhugam.backend.entity.QBook;
import com.deokhugam.backend.mapper.BookMapper;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.ComparableExpressionBase; // 비교 가능 표현식 임포트
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class BookQueryRepositoryImpl implements BookQueryRepository {

    private final JPAQueryFactory queryFactory; // QueryDSL JPA 쿼리 팩토리 의존성 보관
    private final BookMapper bookMapper; // 엔티티↔DTO 매핑을 위한 매퍼 의존성 보관

    private static final QBook b = QBook.book; // QBook 정적 참조를 생성해 사용 편의 확보

    @Override // 인터페이스 메서드 구현 시작
    public CursorPageResponseBookDto findByKeywordWithCursor( // 커서 기반 목록 조회 구현
                                                              String keyword, // 검색어
                                                              String orderBy, // 정렬 기준
                                                              Sort.Direction direction, // 정렬 방향
                                                              UUID cursor, // 커서 id
                                                              Instant after, // 보조 커서 createdAt
                                                              int limit // 페이지 크기
    ) {
        Sort.Direction dir = (direction != null) ? direction : Sort.Direction.DESC; // 정렬 방향 기본값을 DESC로 설정
        int size = (limit > 0) ? limit : 50; // 페이지 크기 기본값 50 설정
        String sortKey = (orderBy == null || orderBy.isBlank()) // 정렬 키가 비었는지 검사
                ? "title" // 기본 정렬 키를 title로 설정
                : orderBy.toLowerCase(Locale.ROOT); // 제공된 값을 소문자로 변환해 사용

        BooleanBuilder where = new BooleanBuilder(); // 동적 조건 생성을 위한 빌더 생성
        where.and(b.deletedAt.isNull()); // 논리삭제 되지 않은 도서만 조회

        if (keyword != null && !keyword.isBlank()) { // 검색어가 제공된 경우
            String kw = "%" + keyword.trim() + "%"; // 부분일치 패턴을 생성
            where.and( // OR 조건으로 제목/저자/ISBN을 부분일치 매칭
                    b.title.likeIgnoreCase(kw)
                            .or(b.author.likeIgnoreCase(kw))
                            .or(b.isbn.likeIgnoreCase(kw))
            ); // where 조건 완성
        }

        if (after != null && cursor != null) { // 커서 페이징 조건(보조 커서와 id가 함께 온 경우)
            if (dir == Sort.Direction.DESC) { // 내림차순인 경우
                where.and( // createdAt이 더 과거이거나, 같다면 id가 더 작은 레코드를 선택
                        b.createdAt.lt(after)
                                .or(b.createdAt.eq(after).and(b.id.lt(cursor)))
                ); // 커서 조건 완성
            } else { // 오름차순인 경우
                where.and( // createdAt이 더 미래이거나, 같다면 id가 더 큰 레코드를 선택
                        b.createdAt.gt(after)
                                .or(b.createdAt.eq(after).and(b.id.gt(cursor)))
                ); // 커서 조건 완성
            }
        }

        OrderSpecifier<?>[] order = buildOrder(sortKey, dir); // 정렬 지정자 배열 생성(주 정렬 + createdAt + id)

        List<Book> rows = queryFactory // 실제 데이터 조회 시작
                .selectFrom(b) // books 테이블을 선택
                .where(where) // 위에서 만든 동적 조건 적용
                .orderBy(order) // 정렬 지정자 적용
                .limit(size + 1L) // 다음 페이지 여부 판단을 위해 1건 더 조회
                .fetch(); // 리스트로 결과 수집

        boolean hasNext = rows.size() > size; // 조회 결과가 size보다 크면 다음 페이지가 존재
        if (hasNext) { rows.remove(rows.size() - 1); } // 마지막 1건은 미리보기 용이므로 제거

        Long totalCount = queryFactory // 총 개수 조회(커서 조건 제외, 검색/삭제 조건만 반영)
                .select(b.count()) // count(*) 선택
                .from(b) // from books
                .where(whereWithoutCursor(keyword)) // 커서 조건을 제외한 where 재구성
                .fetchOne(); // 단일 결과 수신

        long totalElements = (totalCount != null) ? totalCount : 0L; // 널 가드 후 기본값 처리

        List<BookDto> content = rows.stream() // 엔티티 리스트를 스트림으로 변환
                .map(bookMapper::toDto) // 각 엔티티를 DTO로 매핑
                .toList(); // 리스트로 수집

        String nextCursor = null; // 다음 커서 id 초기값
        Instant nextAfter = null; // 다음 after(createdAt) 초기값
        if (hasNext && !rows.isEmpty()) { // 다음 페이지가 있고 결과가 비어있지 않다면
            Book last = rows.get(rows.size() - 1); // 마지막 요소를 취득
            nextCursor = last.getId().toString(); // 다음 커서로 마지막 id를 사용
            nextAfter = last.getCreatedAt(); // 다음 after로 마지막 createdAt을 사용
        }

        return new CursorPageResponseBookDto( // 커서 페이지 응답 DTO 생성
                content, // 현재 페이지 콘텐츠
                nextCursor, // 다음 커서
                nextAfter, // 다음 after
                size, // 요청 크기
                totalElements, // 전체 개수
                hasNext // 다음 페이지 존재 여부
        ); // 응답 DTO 반환
    }

    private BooleanBuilder whereWithoutCursor(String keyword) { // 커서 제외 where 조건을 재구성하는 헬퍼 메서드
        BooleanBuilder where = new BooleanBuilder(); // 새 BooleanBuilder 생성
        where.and(b.deletedAt.isNull()); // 논리삭제 조건 추가
        if (keyword != null && !keyword.isBlank()) { // 검색어가 존재하면
            String kw = "%" + keyword.trim() + "%"; // like 패턴 구성
            where.and( // 제목/저자/ISBN 부분일치 OR 조건
                    b.title.likeIgnoreCase(kw)
                            .or(b.author.likeIgnoreCase(kw))
                            .or(b.isbn.likeIgnoreCase(kw))
            ); // 조건 완성
        }
        return where; // 완성된 where 반환
    }

    private OrderSpecifier<?>[] buildOrder(String sortKey, Sort.Direction dir) { // 정렬 지정자를 구성하는 헬퍼 메서드
        OrderSpecifier<?> primary; // 주 정렬 지정자를 담을 변수
        if ("publisheddate".equals(sortKey)) { // publishedDate 정렬을 선택한 경우
            primary = (dir == Sort.Direction.DESC) ? b.publishedDate.desc() : b.publishedDate.asc(); // 방향에 따른 지정자 생성
        } else if ("rating".equals(sortKey)) { // rating 정렬을 선택한 경우
            primary = (dir == Sort.Direction.DESC) ? b.rating.desc() : b.rating.asc(); // 방향에 따른 지정자 생성
        } else if ("reviewcount".equals(sortKey)) { // reviewCount 정렬을 선택한 경우
            primary = (dir == Sort.Direction.DESC) ? b.reviewCount.desc() : b.reviewCount.asc(); // 방향에 따른 지정자 생성
        } else { // 기본 또는 title 정렬
            primary = (dir == Sort.Direction.DESC) ? b.title.desc() : b.title.asc(); // 방향에 따른 지정자 생성
        }

        OrderSpecifier<?> secondary = (dir == Sort.Direction.DESC) // 보조 정렬은 createdAt
                ? b.createdAt.desc() // 내림차순이면 createdAt DESC
                : b.createdAt.asc(); // 오름차순이면 createdAt ASC

        OrderSpecifier<?> tieBreaker = (dir == Sort.Direction.DESC) // 최종 tie-breaker는 id
                ? b.id.desc() // 내림차순이면 id DESC
                : b.id.asc(); // 오름차순이면 id ASC

        return new OrderSpecifier<?>[]{ primary, secondary, tieBreaker }; // 정렬 지정자 배열 반환
    }
}
