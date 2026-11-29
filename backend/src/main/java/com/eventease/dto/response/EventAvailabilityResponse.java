package com.eventease.dto.response;

import java.time.Instant;

public record EventAvailabilityResponse(
        Long eventId,
        String eventName,
        int totalCapacity,
        int availableSeats,
        int activeHolds,
        int confirmedBookings,
        Instant checkedAt
) {
}
