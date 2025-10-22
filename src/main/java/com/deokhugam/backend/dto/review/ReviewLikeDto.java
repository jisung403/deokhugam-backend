package com.deokhugam.backend.dto.review;

public record ReviewLikeDto(
        Long reviewId,
        Long userId,
        boolean liked
) {
}
