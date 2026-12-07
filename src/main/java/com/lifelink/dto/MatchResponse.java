package com.lifelink.dto;

import com.lifelink.model.Match.Status;

import java.time.Instant;

public record MatchResponse(
        Long id,
        Long requestId,
        Long donorId,
        String donorEmail,
        Status status,
        Double distanceKm,
        Instant createdAt,
        Instant updatedAt) implements Identifiable {
}
