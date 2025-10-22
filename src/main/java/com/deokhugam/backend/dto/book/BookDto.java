package com.deokhugam.backend.dto.book;

import java.time.Instant;
import java.time.LocalDate;

public record BookDto(
        Long id,
        String title,
        String author,
        String description,
        String publisher,
        LocalDate publishedDate,
        String isbn,
        String thumbnailUrl,
        int reviewCount,
        double rating,
        Instant createdAt,
        Instant updatedAt
) {
}
