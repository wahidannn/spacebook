package com.spacebook.coworking.availability.dto;

import com.spacebook.coworking.availability.AvailabilityRule;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

public record AvailabilityRuleResponse(
    UUID id,
    UUID spaceId,
    Integer dayOfWeek,
    LocalTime startTime,
    LocalTime endTime,
    Boolean active,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

  public static AvailabilityRuleResponse from(AvailabilityRule rule) {
    return new AvailabilityRuleResponse(
        rule.getId(),
        rule.getSpace().getId(),
        rule.getDayOfWeek(),
        rule.getStartTime(),
        rule.getEndTime(),
        rule.getActive(),
        rule.getCreatedAt(),
        rule.getUpdatedAt()
    );
  }
}
