package com.lifelink.dto;

import com.lifelink.model.BloodType;
import jakarta.validation.constraints.NotNull;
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
public class DonorRequest {

    @NotNull
    private BloodType bloodType;

    @NotNull
    private Double latitude;

    @NotNull
    private Double longitude;

    private Boolean available = true;
}
