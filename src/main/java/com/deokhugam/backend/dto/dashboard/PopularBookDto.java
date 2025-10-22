package com.deokhugam.backend.dto.dashboard;

import java.time.Instant;

public record PopularBookDto(
        Long id,
        Long bookId,
        String title,
        String author,
        String thumbnailUrl,
        String period,
        long rank,
        double score,
        long reviewCount,
        double rating,
        Instant createdAt
) {
}
