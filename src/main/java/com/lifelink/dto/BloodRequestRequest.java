package com.lifelink.dto;

import com.lifelink.model.BloodRequest.Urgency;
import com.lifelink.model.BloodType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record BloodRequestRequest(
        @NotNull BloodType bloodType,
        @NotNull @Min(1) @Max(50) Integer quantity,
        @NotNull Urgency urgency,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude) {
}
