package com.spacebook.coworking.availability.dto;

import java.time.LocalDateTime;

public record AvailabilitySlotResponse(
    LocalDateTime startAt,
    LocalDateTime endAt,
    boolean available
) {
}
