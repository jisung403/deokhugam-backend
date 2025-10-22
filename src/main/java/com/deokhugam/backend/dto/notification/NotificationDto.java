package com.deokhugam.backend.dto.notification;

import java.time.Instant;

public record NotificationDto(
        Long id,
        Long userId,
        Long reviewId,
        String reviewTitle,
        String content,
        boolean confirmed,
        Instant createdAt,
        Instant updatedAt
) {
}
