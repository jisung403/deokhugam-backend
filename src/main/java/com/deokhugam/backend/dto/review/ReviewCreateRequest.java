package com.deokhugam.backend.dto.review;

public record ReviewCreateRequest(
        Long bookId,
        Long userId,
        String content,
        int rating
) {
}
