package com.spacebook.coworking.space.dto;

import com.spacebook.coworking.space.SpaceStatus;
import com.spacebook.coworking.space.SpaceType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record SpaceRequest(
    @NotBlank(message = "Name is required")
    String name,

    @NotNull(message = "Type is required")
    SpaceType type,

    String description,

    @NotNull(message = "Capacity is required")
    @Min(value = 1, message = "Capacity must be at least 1")
    Integer capacity,

    @NotNull(message = "Price per hour is required")
    @DecimalMin(value = "0.00", message = "Price per hour must be at least 0")
    BigDecimal pricePerHour,

    String imageUrl,

    @NotNull(message = "Status is required")
    SpaceStatus status
) {
}
