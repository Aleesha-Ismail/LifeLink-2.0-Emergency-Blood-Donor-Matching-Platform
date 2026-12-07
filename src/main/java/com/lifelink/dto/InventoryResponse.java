package com.lifelink.dto;

import com.lifelink.model.BloodType;

import java.time.Instant;

public record InventoryResponse(
        Long id,
        Long hospitalId,
        String hospitalEmail,
        BloodType bloodType,
        Integer units,
        Instant updatedAt) implements Identifiable {
}
