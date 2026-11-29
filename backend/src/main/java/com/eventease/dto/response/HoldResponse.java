package com.eventease.dto.response;

import com.eventease.entity.Hold;
import com.eventease.entity.HoldStatus;

import java.time.Instant;

public record HoldResponse(
        Long id,
        Long eventId,
        String eventName,
        String eventVenue,
        Instant eventDate,
        int quantity,
        HoldStatus status,
        Instant createdAt,
        Instant expiresAt
) {
    public static HoldResponse from(Hold hold) {
        return new HoldResponse(
                hold.getId(),
                hold.getEvent().getId(),
                hold.getEvent().getName(),
                hold.getEvent().getVenue(),
                hold.getEvent().getEventDate(),
                hold.getQuantity(),
                hold.getStatus(),
                hold.getCreatedAt(),
                hold.getExpiresAt()
        );
    }
}
