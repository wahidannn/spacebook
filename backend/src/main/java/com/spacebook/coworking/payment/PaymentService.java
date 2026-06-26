package com.spacebook.coworking.payment;

import com.spacebook.coworking.availability.AvailabilityCache;
import com.spacebook.coworking.booking.Booking;
import com.spacebook.coworking.booking.BookingRepository;
import com.spacebook.coworking.booking.BookingStatus;
import com.spacebook.coworking.booking.event.BookingEvent;
import com.spacebook.coworking.booking.event.BookingEventPublisher;
import com.spacebook.coworking.booking.event.BookingEventType;
import com.spacebook.coworking.common.exception.BadRequestException;
import com.spacebook.coworking.common.exception.ResourceNotFoundException;
import com.spacebook.coworking.payment.dto.PaymentResponse;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {

  private final PaymentRepository paymentRepository;
  private final BookingRepository bookingRepository;
  private final InvoiceNumberGenerator invoiceNumberGenerator;
  private final AvailabilityCache availabilityCache;
  private final BookingEventPublisher eventPublisher;

  public PaymentService(
      PaymentRepository paymentRepository,
      BookingRepository bookingRepository,
      InvoiceNumberGenerator invoiceNumberGenerator,
      AvailabilityCache availabilityCache,
      BookingEventPublisher eventPublisher
  ) {
    this.paymentRepository = paymentRepository;
    this.bookingRepository = bookingRepository;
    this.invoiceNumberGenerator = invoiceNumberGenerator;
    this.availabilityCache = availabilityCache;
    this.eventPublisher = eventPublisher;
  }

  @Transactional
  public Payment createForBooking(Booking booking) {
    Payment payment = new Payment(
        invoiceNumberGenerator.generate(booking.getStartAt().toLocalDate()),
        booking,
        booking.getCustomer(),
        booking.getTotalPrice()
    );
    return paymentRepository.save(payment);
  }

  @Transactional(readOnly = true)
  public List<PaymentResponse> getMyPayments(UUID customerId) {
    return paymentRepository.findAllByCustomerIdOrderByCreatedAtDesc(customerId)
        .stream()
        .map(PaymentResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public PaymentResponse getMyBookingPayment(UUID bookingId, UUID customerId) {
    Payment payment = paymentRepository.findByBookingIdAndCustomerId(bookingId, customerId)
        .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
    return PaymentResponse.from(payment);
  }

  @Transactional
  public PaymentResponse simulateSuccess(UUID paymentId, UUID customerId) {
    Payment payment = requireCustomerPayment(paymentId, customerId);
    payment.markPaid(LocalDateTime.now());

    Booking booking = payment.getBooking();
    if (booking.getStatus() == BookingStatus.PENDING) {
      booking.confirm();
      bookingRepository.save(booking);
      availabilityCache.evict(booking.getSpace().getId(), booking.getStartAt().toLocalDate());
      publish(booking, BookingEventType.BOOKING_CONFIRMED);
    } else if (booking.getStatus() != BookingStatus.CONFIRMED) {
      throw new BadRequestException("Only pending or confirmed bookings can be paid");
    }

    return PaymentResponse.from(paymentRepository.save(payment));
  }

  @Transactional
  public PaymentResponse simulateFailed(UUID paymentId, UUID customerId) {
    Payment payment = requireCustomerPayment(paymentId, customerId);
    payment.markFailed(LocalDateTime.now());
    return PaymentResponse.from(paymentRepository.save(payment));
  }

  @Transactional(readOnly = true)
  public List<PaymentResponse> getTodayPayments() {
    LocalDate today = LocalDate.now();
    return paymentRepository.findAllByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtDesc(
            today.atStartOfDay(),
            today.plusDays(1).atStartOfDay()
        )
        .stream()
        .map(PaymentResponse::from)
        .toList();
  }

  private Payment requireCustomerPayment(UUID paymentId, UUID customerId) {
    return paymentRepository.findByIdAndCustomerId(paymentId, customerId)
        .orElseThrow(() -> new ResourceNotFoundException("Payment not found"));
  }

  private void publish(Booking booking, BookingEventType eventType) {
    eventPublisher.publish(BookingEvent.of(
        eventType,
        booking.getId(),
        booking.getCustomer().getId(),
        booking.getSpace().getId()
    ));
  }
}
