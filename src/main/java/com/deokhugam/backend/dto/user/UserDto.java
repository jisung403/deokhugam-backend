package com.deokhugam.backend.dto.user;

import java.time.Instant;

public record UserDto(
        Long id,
        String email,
        String nickname,
        Instant createdAt
) {
}
