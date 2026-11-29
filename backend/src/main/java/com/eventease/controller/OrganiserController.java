package com.eventease.controller;

import com.eventease.dto.request.UpdateEventRequest;
import com.eventease.dto.response.ApiResponse;
import com.eventease.dto.response.EventResponse;
import com.eventease.dto.response.OrganiserBookingResponse;
import com.eventease.security.UserPrincipal;
import com.eventease.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/organiser")
@PreAuthorize("hasRole('ORGANISER')")
public class OrganiserController {

    private final EventService eventService;

    public OrganiserController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping("/events")
    public ResponseEntity<ApiResponse<List<EventResponse>>> myEvents(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.ok(eventService.listOrganiserEvents(principal.getId())));
    }

    @PutMapping("/events/{id}")
    public ResponseEntity<ApiResponse<EventResponse>> updateEvent(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateEventRequest request) {
        EventResponse updated = eventService.updateEvent(principal.getId(), id, request);
        return ResponseEntity.ok(ApiResponse.ok("Event updated successfully", updated));
    }

    @GetMapping("/events/{id}/bookings")
    public ResponseEntity<ApiResponse<List<OrganiserBookingResponse>>> eventBookings(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(eventService.listOrganiserEventBookings(principal.getId(), id)));
    }
}
