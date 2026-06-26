package com.spacebook.coworking.booking.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.UUID;

public record BookingRequest(
    @NotNull UUID spaceId,
    @NotNull LocalDateTime startAt,
    @NotNull LocalDateTime endAt,
    String notes
) {
}
