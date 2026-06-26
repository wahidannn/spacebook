package com.spacebook.coworking.availability.dto;

import com.spacebook.coworking.availability.BlockedSlot;
import java.time.LocalDateTime;
import java.util.UUID;

public record BlockedSlotResponse(
    UUID id,
    UUID spaceId,
    LocalDateTime startAt,
    LocalDateTime endAt,
    String reason,
    UUID createdBy,
    LocalDateTime createdAt
) {

  public static BlockedSlotResponse from(BlockedSlot blockedSlot) {
    return new BlockedSlotResponse(
        blockedSlot.getId(),
        blockedSlot.getSpace().getId(),
        blockedSlot.getStartAt(),
        blockedSlot.getEndAt(),
        blockedSlot.getReason(),
        blockedSlot.getCreatedBy().getId(),
        blockedSlot.getCreatedAt()
    );
  }
}
