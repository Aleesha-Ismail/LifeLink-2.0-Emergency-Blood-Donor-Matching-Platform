package com.lifelink.dto;

import com.lifelink.model.BloodType;

import java.util.Map;

public record AnalyticsResponse(
        long users,
        long donors,
        long availableDonors,
        long hospitals,
        long openRequests,
        long fulfilledRequests,
        long proposedMatches,
        long completedMatches,
        Map<BloodType, Long> inventoryUnits) {
}
