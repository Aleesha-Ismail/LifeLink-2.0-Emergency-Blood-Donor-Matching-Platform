package com.lifelink.dto;

import com.lifelink.model.BloodType;

import java.time.Instant;

/**
 * A ranked donor candidate for a blood request.
 */
public record DonorMatchResponse(
        Long donorId,
        String email,
        String fullName,
        BloodType bloodType,
        double distanceKm,
        boolean available,
        boolean eligible,
        Instant lastDonated) {
}
