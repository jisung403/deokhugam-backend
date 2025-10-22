package com.deokhugam.backend.dto.dashboard;

import java.time.Instant;

public record PowerUserDto(
        Long userId,
        String nickname,
        String period,
        Instant createdAt,
        long rank,
        double score,
        double reviewScoreSum,
        long likeCount,
        long commentCount
) {
}
