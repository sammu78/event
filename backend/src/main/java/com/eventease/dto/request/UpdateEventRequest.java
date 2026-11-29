package com.eventease.dto.request;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record UpdateEventRequest(
        @NotBlank(message = "Event name is required")
        @Size(min = 3, max = 200, message = "Event name must be between 3 and 200 characters")
        String name,

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 5000, message = "Description must be between 10 and 5000 characters")
        String description,

        @NotBlank(message = "Venue is required")
        @Size(min = 2, max = 255, message = "Venue must be between 2 and 255 characters")
        String venue,

        @NotNull(message = "Event date and time is required")
        @Future(message = "Event date must be in the future")
        Instant eventDate,

        @NotNull(message = "Capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1")
        @Max(value = 1000000, message = "Capacity must not exceed 1,000,000")
        Integer capacity
) {
}
