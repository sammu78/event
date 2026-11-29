package com.eventease.dto.request;

public record ConfirmHoldRequest(
        String idempotencyKey
) {
}
