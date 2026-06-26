package com.spacebook.coworking.booking.dto;

import com.spacebook.coworking.booking.Booking;
import com.spacebook.coworking.booking.BookingStatus;
import com.spacebook.coworking.payment.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record BookingResponse(
    UUID id,
    String bookingCode,
    UUID spaceId,
    String spaceName,
    UUID customerId,
    String customerName,
    LocalDateTime startAt,
    LocalDateTime endAt,
    BookingStatus status,
    PaymentStatus paymentStatus,
    BigDecimal totalPrice,
    String notes,
    LocalDateTime createdAt,
    LocalDateTime updatedAt,
    LocalDateTime cancelledAt
) {

  public static BookingResponse from(Booking booking) {
    return from(booking, null);
  }

  public static BookingResponse from(Booking booking, PaymentStatus paymentStatus) {
    return new BookingResponse(
        booking.getId(),
        booking.getBookingCode(),
        booking.getSpace().getId(),
        booking.getSpace().getName(),
        booking.getCustomer().getId(),
        booking.getCustomer().getFullName(),
        booking.getStartAt(),
        booking.getEndAt(),
        booking.getStatus(),
        paymentStatus,
        booking.getTotalPrice(),
        booking.getNotes(),
        booking.getCreatedAt(),
        booking.getUpdatedAt(),
        booking.getCancelledAt()
    );
  }
}
