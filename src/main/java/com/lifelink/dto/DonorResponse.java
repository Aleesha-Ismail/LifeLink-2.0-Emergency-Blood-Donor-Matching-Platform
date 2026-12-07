package com.lifelink.dto;

import com.lifelink.model.BloodType;

import java.time.Instant;

public record DonorResponse(
        Long id,
        String email,
        String fullName,
        BloodType bloodType,
        Double latitude,
        Double longitude,
        Boolean available,
        Instant lastDonated,
        Instant eligibleFrom,
        boolean eligible) implements Identifiable {
}
