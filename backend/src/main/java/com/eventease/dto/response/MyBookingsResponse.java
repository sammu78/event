package com.eventease.dto.response;

import java.util.List;

public record MyBookingsResponse(
        List<HoldResponse> holds,
        List<BookingResponse> bookings
) {
}
