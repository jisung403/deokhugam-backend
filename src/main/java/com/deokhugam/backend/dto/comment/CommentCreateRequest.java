package com.deokhugam.backend.dto.comment;

import java.util.UUID;

public record CommentCreateRequest(
        UUID reviewId,
        UUID userId,
        String content
) {
}
