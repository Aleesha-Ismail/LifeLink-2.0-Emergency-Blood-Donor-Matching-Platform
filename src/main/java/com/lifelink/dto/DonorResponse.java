package com.lifelink.dto;

import com.lifelink.model.BloodType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DonorResponse {

    private Long id;
    private String email;
    private BloodType bloodType;
    private Double latitude;
    private Double longitude;
    private Boolean available;
    private Instant lastDonated;
}
