package com.eventease.dto.response;

import com.eventease.entity.Booking;
import com.eventease.entity.BookingStatus;

import java.time.Instant;

public record OrganiserBookingResponse(
        Long bookingId,
        Long holdId,
        Long userId,
        String attendeeName,
        String attendeeEmail,
        int quantity,
        BookingStatus status,
        Instant createdAt,
        Instant cancelledAt
) {
    public static OrganiserBookingResponse from(Booking booking) {
        return new OrganiserBookingResponse(
                booking.getId(),
                booking.getHold().getId(),
                booking.getUser().getId(),
                booking.getUser().getName(),
                booking.getUser().getEmail(),
                booking.getQuantity(),
                booking.getStatus(),
                booking.getCreatedAt(),
                booking.getCancelledAt()
        );
    }
}
