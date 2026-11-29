package com.eventease.dto.response;

public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserSummaryResponse user
) {
}
