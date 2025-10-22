package com.deokhugam.backend.dto.comment;

public record CommentCreateRequest(
        Long reviewId,
        Long userId,
        String content
) {
}
