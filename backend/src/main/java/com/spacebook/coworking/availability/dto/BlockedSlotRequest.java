package com.spacebook.coworking.availability.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

public record BlockedSlotRequest(
    @NotNull(message = "Start date/time is required")
    LocalDateTime startAt,

    @NotNull(message = "End date/time is required")
    LocalDateTime endAt,

    String reason
) {
}
