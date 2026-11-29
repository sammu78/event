package com.eventease.dto.response;

public record EventReconciliationResponse(
        Long eventId,
        String eventName,
        int capacity,
        int recordedAvailableSeats,
        int activeHoldsSeats,
        int confirmedBookingsSeats,
        int expectedAvailableSeats,
        int discrepancy,
        boolean consistent
) {
}
