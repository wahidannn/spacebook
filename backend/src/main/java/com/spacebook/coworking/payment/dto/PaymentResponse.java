package com.spacebook.coworking.payment.dto;

import com.spacebook.coworking.payment.Payment;
import com.spacebook.coworking.payment.PaymentMethod;
import com.spacebook.coworking.payment.PaymentStatus;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record PaymentResponse(
    UUID id,
    String invoiceNumber,
    UUID bookingId,
    String bookingCode,
    UUID customerId,
    String customerName,
    BigDecimal amount,
    PaymentStatus status,
    PaymentMethod method,
    LocalDateTime paidAt,
    LocalDateTime failedAt,
    LocalDateTime expiredAt,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {

  public static PaymentResponse from(Payment payment) {
    return new PaymentResponse(
        payment.getId(),
        payment.getInvoiceNumber(),
        payment.getBooking().getId(),
        payment.getBooking().getBookingCode(),
        payment.getCustomer().getId(),
        payment.getCustomer().getFullName(),
        payment.getAmount(),
        payment.getStatus(),
        payment.getMethod(),
        payment.getPaidAt(),
        payment.getFailedAt(),
        payment.getExpiredAt(),
        payment.getCreatedAt(),
        payment.getUpdatedAt()
    );
  }
}
