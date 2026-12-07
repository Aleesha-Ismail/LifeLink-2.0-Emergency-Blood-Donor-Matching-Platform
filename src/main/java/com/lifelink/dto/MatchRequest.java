package com.lifelink.dto;

import jakarta.validation.constraints.NotNull;

public record MatchRequest(
        @NotNull Long requestId,
        @NotNull Long donorId) {
}
