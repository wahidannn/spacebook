package com.spacebook.coworking.availability.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record AvailabilityResponse(
    UUID spaceId,
    LocalDate date,
    List<AvailabilitySlotResponse> slots
) {
}
