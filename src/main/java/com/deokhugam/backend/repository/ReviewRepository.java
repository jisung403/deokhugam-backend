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

    // ========== 일반 리뷰 목록 (최신순, soft delete 제외) ==========
    @Query("SELECT r FROM Review r WHERE r.deletedAt IS NULL ORDER BY r.createdAt DESC")
    List<Review> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("SELECT r FROM Review r WHERE r.createdAt < :createdAt AND r.deletedAt IS NULL ORDER BY r.createdAt DESC")
    List<Review> findByCreatedAtBeforeOrderByCreatedAtDesc(
            @Param("createdAt") Instant createdAt,
            Pageable pageable
    );

    @Query("SELECT r FROM Review r WHERE r.book.id = :bookId AND r.deletedAt IS NULL ORDER BY r.createdAt DESC")
    List<Review> findByBookIdOrderByCreatedAtDesc(
            @Param("bookId") UUID bookId,
            Pageable pageable
    );

    @Query("SELECT r FROM Review r WHERE r.book.id = :bookId AND r.createdAt < :createdAt AND r.deletedAt IS NULL ORDER BY r.createdAt DESC")
    List<Review> findByBookIdAndCreatedAtBeforeOrderByCreatedAtDesc(
            @Param("bookId") UUID bookId,
            @Param("createdAt") Instant createdAt,
            Pageable pageable
    );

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
}
