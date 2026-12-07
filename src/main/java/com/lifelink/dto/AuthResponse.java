package com.lifelink.dto;

import com.lifelink.model.Role;

public record AuthResponse(
        String accessToken,
        String refreshToken,
        String type,
        long expiresIn,
        String email,
        String fullName,
        Role role) {
}
