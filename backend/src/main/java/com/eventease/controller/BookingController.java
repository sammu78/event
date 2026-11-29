package com.eventease.controller;

import com.eventease.dto.request.ConfirmHoldRequest;
import com.eventease.dto.response.ApiResponse;
import com.eventease.dto.response.BookingResponse;
import com.eventease.dto.response.MyBookingsResponse;
import com.eventease.security.UserPrincipal;
import com.eventease.service.BookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@PreAuthorize("hasRole('USER')")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping("/api/holds/{id}/confirm")
    public ResponseEntity<ApiResponse<BookingResponse>> confirmHold(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestHeader(value = "Idempotency-Key", required = false) String headerKey,
            @RequestBody(required = false) ConfirmHoldRequest body) {
        String key = (headerKey != null && !headerKey.isBlank())
                ? headerKey
                : (body != null ? body.idempotencyKey() : null);
        BookingResponse booking = bookingService.confirmHold(principal.getId(), id, key);
        return ResponseEntity.ok(ApiResponse.ok("Booking confirmed successfully", booking));
    }

    @DeleteMapping("/api/bookings/{id}")
    public ResponseEntity<ApiResponse<BookingResponse>> cancelBooking(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        BookingResponse cancelled = bookingService.cancelBooking(principal.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Booking cancelled successfully", cancelled));
    }

    @GetMapping("/api/bookings/my")
    public ResponseEntity<ApiResponse<MyBookingsResponse>> myBookings(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(bookingService.getMyBookings(principal.getId())));
    }
}
