package com.spacebook.coworking.booking.dto;

import com.spacebook.coworking.booking.BookingStatus;
import com.spacebook.coworking.booking.CustomerBookingView;
import com.spacebook.coworking.payment.PaymentStatus;
import java.time.LocalDate;
import java.util.UUID;

public record CustomerBookingSearchRequest(
    UUID customerId,
    CustomerBookingView view,
    BookingStatus status,
    PaymentStatus paymentStatus,
    LocalDate dateFrom,
    LocalDate dateTo,
    int page,
    int size
) {
}
