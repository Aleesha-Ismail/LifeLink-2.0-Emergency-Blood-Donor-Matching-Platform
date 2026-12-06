package com.lifelink.dto;

import com.lifelink.model.Match.Status;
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
public class MatchResponse {

    private Long id;
    private Long requestId;
    private Long donorId;
    private Status status;
    private Instant createdAt;
}
