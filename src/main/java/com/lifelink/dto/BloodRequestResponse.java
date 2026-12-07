package com.lifelink.dto;

import com.lifelink.model.BloodRequest.Status;
import com.lifelink.model.BloodRequest.Urgency;
import com.lifelink.model.BloodType;

import java.time.Instant;

public record BloodRequestResponse(
        Long id,
        String requesterEmail,
        BloodType bloodType,
        Integer quantity,
        Urgency urgency,
        Double latitude,
        Double longitude,
        Status status,
        Instant createdAt,
        Instant fulfilledAt) implements Identifiable {
}
