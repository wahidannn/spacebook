package com.spacebook.coworking.booking.dto;

import com.spacebook.coworking.booking.BookingStatus;
import com.spacebook.coworking.payment.PaymentStatus;
import java.time.LocalDate;
import java.util.UUID;

public record StaffBookingSearchRequest(
    LocalDate date,
    BookingStatus status,
    PaymentStatus paymentStatus,
    UUID spaceId,
    String bookingCode,
    int page,
    int size
) {
}
