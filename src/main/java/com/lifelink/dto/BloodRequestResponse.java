package com.lifelink.dto;

import com.lifelink.model.BloodRequest.Status;
import com.lifelink.model.BloodRequest.Urgency;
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
public class BloodRequestResponse {

    private Long id;
    private String requesterEmail;
    private BloodType bloodType;
    private Integer quantity;
    private Urgency urgency;
    private Double latitude;
    private Double longitude;
    private Status status;
    private Instant createdAt;
}
