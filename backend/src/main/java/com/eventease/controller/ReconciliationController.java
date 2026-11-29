package com.eventease.controller;

import com.eventease.dto.response.ApiResponse;
import com.eventease.dto.response.EventReconciliationResponse;
import com.eventease.service.ReconciliationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reconciliation")
@PreAuthorize("hasRole('ORGANISER')")
public class ReconciliationController {

    private final ReconciliationService reconciliationService;

    public ReconciliationController(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @GetMapping("/events")
    public ResponseEntity<ApiResponse<List<EventReconciliationResponse>>> reconcileAll() {
        return ResponseEntity.ok(ApiResponse.ok(reconciliationService.reconcileAllEvents()));
    }

    @GetMapping("/events/{id}")
    public ResponseEntity<ApiResponse<EventReconciliationResponse>> reconcileEvent(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(reconciliationService.reconcileEvent(id)));
    }
}
