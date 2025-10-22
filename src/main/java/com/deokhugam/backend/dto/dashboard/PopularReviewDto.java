package com.deokhugam.backend.dto.dashboard;

import java.time.Instant;

public record PopularReviewDto(
        Long id,
        Long reviewId,
        Long bookId,
        String bookTitle,
        String bookThumbnailUrl,
        Long userId,
        String userNickname,
        String reviewContent,
        double reviewRating,
        String period,
        Instant createdAt,
        long rank,
        double score,
        long likeCount,
        long commentCount
) {
}
