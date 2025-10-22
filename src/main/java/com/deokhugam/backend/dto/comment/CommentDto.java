package com.deokhugam.backend.dto.comment;

import java.time.Instant;

public record CommentDto(
        Long id,
        Long reviewId,
        Long userId,
        String userNickname,
        String content,
        Instant createdAt,
        Instant updatedAt
) {
}
