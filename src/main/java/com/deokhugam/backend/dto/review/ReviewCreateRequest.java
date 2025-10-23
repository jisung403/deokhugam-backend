package com.deokhugam.backend.dto.review;

import java.util.UUID;

public record ReviewCreateRequest(
        UUID bookId,
        UUID userId,
        String content,
        int rating
) {
}
