package com.lifelink.dto;

import com.lifelink.model.BloodType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record InventoryRequest(
        @NotNull BloodType bloodType,
        @NotNull @PositiveOrZero Integer units) {
}
