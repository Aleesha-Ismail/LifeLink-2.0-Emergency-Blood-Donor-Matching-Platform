package com.lifelink.dto;

import com.lifelink.model.BloodType;
import com.lifelink.model.Role;

import java.time.Instant;

public record AdminUserResponse(
        Long id,
        String email,
        String fullName,
        Role role,
        Boolean enabled,
        Instant createdAt) {
}
