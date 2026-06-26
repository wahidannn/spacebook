package com.spacebook.coworking.payment;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

  boolean existsByInvoiceNumber(String invoiceNumber);

  Optional<Payment> findByBookingId(UUID bookingId);

  Optional<Payment> findByBookingIdAndCustomerId(UUID bookingId, UUID customerId);

  Optional<Payment> findByIdAndCustomerId(UUID id, UUID customerId);

  List<Payment> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);

  List<Payment> findAllByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
      LocalDateTime startInclusive,
      LocalDateTime endExclusive
  );
}
