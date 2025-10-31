package com.deokhugam.backend.repository;

import com.deokhugam.backend.entity.Period;
import com.deokhugam.backend.entity.PopularReview;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface PopularReviewRepository extends JpaRepository<PopularReview, UUID> {

    // ========== 인기 리뷰 조회 (Period + 커서 기반, 내림차순 고정) ==========
    @Query("""
    SELECT pr FROM PopularReview pr 
    LEFT JOIN FETCH pr.review r
    LEFT JOIN FETCH r.user
    LEFT JOIN FETCH r.book
    WHERE pr.period = :period
    AND (
        (:cursorScore IS NOT NULL AND :cursorCreatedAt IS NOT NULL AND 
            (pr.score < :cursorScore OR (pr.score = :cursorScore AND r.createdAt < :cursorCreatedAt))
        )
        OR (:cursorScore IS NULL OR :cursorCreatedAt IS NULL)
    )
    ORDER BY pr.score DESC, r.createdAt DESC
    """)
    List<PopularReview> findPopularReviewsWithCursor(
            @Param("period") Period period,
            @Param("cursorScore") Double cursorScore,
            @Param("cursorCreatedAt") Instant cursorCreatedAt,
            Pageable pageable
    );

    // ========== 기간별 인기 리뷰 총 개수 ==========
    @Query("SELECT COUNT(pr) FROM PopularReview pr WHERE pr.period = :period")
    long countByPeriod(@Param("period") Period period);


}
