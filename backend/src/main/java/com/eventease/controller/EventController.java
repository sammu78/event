package com.eventease.controller;

import com.eventease.dto.request.CreateEventRequest;
import com.eventease.dto.response.ApiResponse;
import com.eventease.dto.response.EventAvailabilityResponse;
import com.eventease.dto.response.EventResponse;
import com.eventease.security.UserPrincipal;
import com.eventease.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @PostMapping
    @PreAuthorize("hasRole('ORGANISER')")
    public ResponseEntity<ApiResponse<EventResponse>> createEvent(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateEventRequest request) {
        EventResponse created = eventService.createEvent(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Event created successfully", created));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<EventResponse>>> listEvents() {
        return ResponseEntity.ok(ApiResponse.ok(eventService.listEvents()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<EventResponse>> getEvent(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(eventService.getEvent(id)));
    }

    @GetMapping("/{id}/availability")
    public ResponseEntity<ApiResponse<EventAvailabilityResponse>> getAvailability(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(eventService.getAvailability(id)));
    }
}
