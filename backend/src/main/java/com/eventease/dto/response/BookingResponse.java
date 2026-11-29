package com.eventease.dto.response;

import com.eventease.entity.Booking;
import com.eventease.entity.BookingStatus;

import java.time.Instant;

public record BookingResponse(
        Long id,
        Long holdId,
        Long eventId,
        String eventName,
        String eventVenue,
        Instant eventDate,
        int quantity,
        BookingStatus status,
        String idempotencyKey,
        Instant createdAt,
        Instant cancelledAt
) {
    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                booking.getHold().getId(),
                booking.getEvent().getId(),
                booking.getEvent().getName(),
                booking.getEvent().getVenue(),
                booking.getEvent().getEventDate(),
                booking.getQuantity(),
                booking.getStatus(),
                booking.getIdempotencyKey(),
                booking.getCreatedAt(),
                booking.getCancelledAt()
        );
    }
}
