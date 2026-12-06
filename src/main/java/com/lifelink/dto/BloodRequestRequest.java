package com.lifelink.dto;

import com.lifelink.model.BloodRequest.Urgency;
import com.lifelink.model.BloodType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BloodRequestRequest {

    @NotNull
    private BloodType bloodType;

    @NotNull
    @Positive
    private Integer quantity;

    @NotNull
    private Urgency urgency;

    @NotNull
    private Double latitude;

    @NotNull
    private Double longitude;
}
