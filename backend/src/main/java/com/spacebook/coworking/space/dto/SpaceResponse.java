package com.spacebook.coworking.space.dto;

import com.spacebook.coworking.space.Space;
import com.spacebook.coworking.space.SpaceStatus;
import com.spacebook.coworking.space.SpaceType;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record SpaceResponse(
    UUID id,
    String name,
    SpaceType type,
    String description,
    Integer capacity,
    BigDecimal pricePerHour,
    String imageUrl,
    SpaceStatus status,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

  public static SpaceResponse from(Space space) {
    return new SpaceResponse(
        space.getId(),
        space.getName(),
        space.getType(),
        space.getDescription(),
        space.getCapacity(),
        space.getPricePerHour(),
        space.getImageUrl(),
        space.getStatus(),
        space.getCreatedAt(),
        space.getUpdatedAt()
    );
  }
}
