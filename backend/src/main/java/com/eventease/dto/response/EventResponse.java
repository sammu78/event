package com.eventease.dto.response;

import com.eventease.entity.Event;
import java.time.Instant;

public record EventResponse(
        Long id,
        Long organiserId,
        String organiserName,
        String name,
        String description,
        String venue,
        Instant eventDate,
        int capacity,
        int availableSeats,
        int activeHolds,
        int confirmedBookings,
        Instant createdAt
) {
    public static EventResponse from(Event event, int activeHolds, int confirmedBookings) {
        return new EventResponse(
                event.getId(),
                event.getOrganiser().getId(),
                event.getOrganiser().getName(),
                event.getName(),
                event.getDescription(),
                event.getVenue(),
                event.getEventDate(),
                event.getCapacity(),
                event.getAvailableSeats(),
                activeHolds,
                confirmedBookings,
                event.getCreatedAt()
        );
    }
}
