package com.deokhugam.backend.dto.review;

public record ReviewUpdateRequest(
        String content,
        int rating
) {
}
