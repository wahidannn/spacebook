package com.spacebook.coworking.booking;

import com.spacebook.coworking.payment.Payment;
import com.spacebook.coworking.payment.PaymentStatus;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

final class BookingSpecifications {

  private BookingSpecifications() {
  }

  static Specification<Booking> startAtOnDate(LocalDate date) {
    return (root, query, criteriaBuilder) -> {
      if (date == null) {
        return criteriaBuilder.conjunction();
      }

      LocalDateTime startInclusive = date.atStartOfDay();
      LocalDateTime endExclusive = date.plusDays(1).atStartOfDay();
      return criteriaBuilder.and(
          criteriaBuilder.greaterThanOrEqualTo(root.get("startAt"), startInclusive),
          criteriaBuilder.lessThan(root.get("startAt"), endExclusive)
      );
    };
  }

  static Specification<Booking> belongsToCustomer(UUID customerId) {
    return (root, query, criteriaBuilder) -> criteriaBuilder.equal(root.get("customer").get("id"), customerId);
  }

  static Specification<Booking> startAtBetween(LocalDate dateFrom, LocalDate dateTo) {
    return (root, query, criteriaBuilder) -> {
      if (dateFrom == null && dateTo == null) {
        return criteriaBuilder.conjunction();
      }
      if (dateFrom != null && dateTo != null) {
        return criteriaBuilder.and(
            criteriaBuilder.greaterThanOrEqualTo(root.get("startAt"), dateFrom.atStartOfDay()),
            criteriaBuilder.lessThan(root.get("startAt"), dateTo.plusDays(1).atStartOfDay())
        );
      }
      if (dateFrom != null) {
        return criteriaBuilder.greaterThanOrEqualTo(root.get("startAt"), dateFrom.atStartOfDay());
      }

      return criteriaBuilder.lessThan(root.get("startAt"), dateTo.plusDays(1).atStartOfDay());
    };
  }

  static Specification<Booking> matchesCustomerView(CustomerBookingView view, LocalDateTime now) {
    return (root, query, criteriaBuilder) -> switch (view) {
      case ALL -> criteriaBuilder.conjunction();
      case UPCOMING -> criteriaBuilder.and(
          criteriaBuilder.greaterThanOrEqualTo(root.get("startAt"), now),
          root.get("status").in(List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED))
      );
      case PAST -> criteriaBuilder.or(
          criteriaBuilder.lessThan(root.get("endAt"), now),
          root.get("status").in(List.of(BookingStatus.CANCELLED, BookingStatus.COMPLETED, BookingStatus.NO_SHOW))
      );
    };
  }

  static Specification<Booking> hasStatus(BookingStatus status) {
    return (root, query, criteriaBuilder) -> status == null
        ? criteriaBuilder.conjunction()
        : criteriaBuilder.equal(root.get("status"), status);
  }

  static Specification<Booking> hasSpace(UUID spaceId) {
    return (root, query, criteriaBuilder) -> spaceId == null
        ? criteriaBuilder.conjunction()
        : criteriaBuilder.equal(root.get("space").get("id"), spaceId);
  }

  static Specification<Booking> hasBookingCode(String bookingCode) {
    return (root, query, criteriaBuilder) -> {
      if (bookingCode == null || bookingCode.isBlank()) {
        return criteriaBuilder.conjunction();
      }

      return criteriaBuilder.equal(
          criteriaBuilder.lower(root.get("bookingCode")),
          bookingCode.trim().toLowerCase(Locale.ROOT)
      );
    };
  }

  static Specification<Booking> hasPaymentStatus(PaymentStatus paymentStatus) {
    return (root, query, criteriaBuilder) -> {
      if (paymentStatus == null) {
        return criteriaBuilder.conjunction();
      }

      Subquery<UUID> subquery = query.subquery(UUID.class);
      Root<Payment> paymentRoot = subquery.from(Payment.class);
      subquery.select(paymentRoot.get("booking").get("id"));
      subquery.where(
          criteriaBuilder.equal(paymentRoot.get("booking").get("id"), root.get("id")),
          criteriaBuilder.equal(paymentRoot.get("status"), paymentStatus)
      );
      return criteriaBuilder.exists(subquery);
    };
  }
}
