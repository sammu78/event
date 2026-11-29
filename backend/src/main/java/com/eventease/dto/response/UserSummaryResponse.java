package com.eventease.dto.response;

import com.eventease.entity.Role;
import com.eventease.entity.User;

import java.time.Instant;

public record UserSummaryResponse(
        Long id,
        String name,
        String email,
        Role role,
        Instant createdAt
) {
    public static UserSummaryResponse from(User user) {
        return new UserSummaryResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}
