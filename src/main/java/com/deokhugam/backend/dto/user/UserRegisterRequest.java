package com.deokhugam.backend.dto.user;

public record UserRegisterRequest(
        String email,
        String nickname,
        String password
) {
}
