package com.spacebook.coworking.booking.event;

import java.time.Instant;
import java.util.UUID;

public record BookingEvent(
    UUID eventId,
    BookingEventType eventType,
    UUID bookingId,
    UUID customerId,
    UUID spaceId,
    Instant occurredAt
) {

  public static BookingEvent of(BookingEventType eventType, UUID bookingId, UUID customerId, UUID spaceId) {
    return new BookingEvent(UUID.randomUUID(), eventType, bookingId, customerId, spaceId, Instant.now());
  }
}
