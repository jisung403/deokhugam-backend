package com.deokhugam.backend.dto.review;

import java.time.Instant;

public record ReviewDto(
        Long id,
        Long bookId,
        String bookTitle,
        String bookThumbnailUrl,
        Long userId,
        String userNickname,
        String content,
        int rating,
        int likeCount,
        int commentCount,
        boolean likedByMe,
        Instant createdAt,
        Instant updatedAt
) {
}
