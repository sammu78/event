package com.eventease.controller;

import com.eventease.dto.request.CreateHoldRequest;
import com.eventease.dto.response.ApiResponse;
import com.eventease.dto.response.HoldResponse;
import com.eventease.security.UserPrincipal;
import com.eventease.service.HoldService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@PreAuthorize("hasRole('USER')")
public class HoldController {

    private final HoldService holdService;

    public HoldController(HoldService holdService) {
        this.holdService = holdService;
    }

    @PostMapping("/api/events/{eventId}/holds")
    public ResponseEntity<ApiResponse<HoldResponse>> createHold(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long eventId,
            @Valid @RequestBody CreateHoldRequest request) {
        HoldResponse hold = holdService.createHold(principal.getId(), eventId, request.quantity());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Seats held successfully", hold));
    }

    @GetMapping("/api/holds/{id}")
    public ResponseEntity<ApiResponse<HoldResponse>> getHold(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(holdService.getHold(principal.getId(), id)));
    }

    @DeleteMapping("/api/holds/{id}")
    public ResponseEntity<ApiResponse<HoldResponse>> cancelHold(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        HoldResponse cancelled = holdService.cancelHold(principal.getId(), id);
        return ResponseEntity.ok(ApiResponse.ok("Hold cancelled successfully", cancelled));
    }
}
