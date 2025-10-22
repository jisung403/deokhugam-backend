package com.deokhugam.backend.dto.user;

public record UserLoginRequest(
        String email,
        String password
) {
}
