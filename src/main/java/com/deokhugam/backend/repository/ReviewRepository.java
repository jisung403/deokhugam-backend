package com.deokhugam.backend.repository;

import com.deokhugam.backend.entity.Review;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {

    // ========== 단일 조회 (soft delete 체크) ==========
    @Query("SELECT r FROM Review r WHERE r.id = :id AND r.deletedAt IS NULL")
    Optional<Review> findById(@Param("id") UUID id);

    // ========== 인기 리뷰 (좋아요순, soft delete 제외) ==========
    @Query("SELECT r FROM Review r WHERE r.deletedAt IS NULL ORDER BY r.likeCount DESC, r.createdAt DESC")
    List<Review> findAllByOrderByLikeCountDescCreatedAtDesc(Pageable pageable);

    @Query("""
        SELECT r FROM Review r 
        WHERE r.deletedAt IS NULL
          AND (r.likeCount < :likeCount 
               OR (r.likeCount = :likeCount AND r.createdAt < :createdAt))
        ORDER BY r.likeCount DESC, r.createdAt DESC
    """)
    List<Review> findPopularReviewsWithCursor(
            @Param("likeCount") Integer likeCount,
            @Param("createdAt") Instant createdAt,
            Pageable pageable
    );

    // ========== 개수 조회 (soft delete 제외) ==========
    @Query("SELECT COUNT(r) FROM Review r WHERE r.deletedAt IS NULL")
    long count();

    @Query("SELECT COUNT(r) FROM Review r WHERE r.book.id = :bookId AND r.deletedAt IS NULL")
    long countByBookId(@Param("bookId") UUID bookId);

    // ========== 중복 체크 (soft delete 제외) ==========
    @Query("SELECT CASE WHEN COUNT(r) > 0 THEN true ELSE false END FROM Review r WHERE r.user.id = :userId AND r.book.id = :bookId AND r.deletedAt IS NULL")
    boolean existsByUserIdAndBookId(
            @Param("userId") UUID userId,
            @Param("bookId") UUID bookId
    );

    // ========== 리뷰 목록 조회(rating 정렬 + keyword 검색) ==========
    @Query("""
    SELECT r FROM Review r 
    LEFT JOIN r.user u
    LEFT JOIN r.book b
    WHERE r.deletedAt IS NULL
    AND (:bookId IS NULL OR r.book.id = :bookId)
    AND (
        :keyword IS NULL OR :keyword = '' OR
        LOWER(u.nickname) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
        LOWER(r.content) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
        LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
    )
    AND (
        :ratingCursor IS NULL OR :createdAtCursor IS NULL OR
        (:isAsc = true AND (r.rating > :ratingCursor OR (r.rating = :ratingCursor AND r.createdAt < :createdAtCursor))) OR
        (:isAsc = false AND (r.rating < :ratingCursor OR (r.rating = :ratingCursor AND r.createdAt < :createdAtCursor)))
    )
    ORDER BY 
        CASE WHEN :isAsc = true THEN r.rating END ASC,
        CASE WHEN :isAsc = false THEN r.rating END DESC,
        r.createdAt DESC
    """)
    List<Review> findWithRatingSort(
            @Param("bookId") UUID bookId,
            @Param("ratingCursor") Integer ratingCursor,
            @Param("createdAtCursor") Instant createdAtCursor,
            @Param("isAsc") boolean isAsc,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    // ========== 리뷰 목록 조회(createdAt 정렬 + keyword 검색) ==========
    @Query("""
    SELECT r FROM Review r 
    LEFT JOIN r.user u
    LEFT JOIN r.book b
    WHERE r.deletedAt IS NULL
    AND (:bookId IS NULL OR r.book.id = :bookId)
    AND (
        :keyword IS NULL OR :keyword = '' OR
        LOWER(u.nickname) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
        LOWER(r.content) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
        LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
    )
    AND (
        :cursor IS NULL OR
        (:isAsc = true AND r.createdAt > :cursor) OR
        (:isAsc = false AND r.createdAt < :cursor)
    )
    ORDER BY 
        CASE WHEN :isAsc = true THEN r.createdAt END ASC,
        CASE WHEN :isAsc = false THEN r.createdAt END DESC
    """)
    List<Review> findWithCreatedAtSort(
            @Param("bookId") UUID bookId,
            @Param("cursor") Instant cursor,
            @Param("isAsc") boolean isAsc,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    // ========== 검색 결과 총 개수 조회 ==========
    @Query("""
    SELECT COUNT(r) FROM Review r 
    LEFT JOIN r.user u
    LEFT JOIN r.book b
    WHERE r.deletedAt IS NULL
    AND (:bookId IS NULL OR r.book.id = :bookId)
    AND (
        LOWER(u.nickname) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
        LOWER(r.content) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
        LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
    )
    """)
    long countByBookIdAndKeyword(
            @Param("bookId") UUID bookId,
            @Param("keyword") String keyword
    );

    @Query("""
    SELECT COUNT(r) FROM Review r 
    LEFT JOIN r.user u
    LEFT JOIN r.book b
    WHERE r.deletedAt IS NULL
    AND (
        LOWER(u.nickname) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
        LOWER(r.content) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
        LOWER(b.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
    )
    """)
    long countByKeyword(@Param("keyword") String keyword);
}
