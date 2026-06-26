package com.spacebook.coworking.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import com.spacebook.coworking.space.Space;
import com.spacebook.coworking.space.SpaceStatus;
import com.spacebook.coworking.space.SpaceType;
import com.spacebook.coworking.user.Role;
import com.spacebook.coworking.user.User;
import com.spacebook.coworking.user.UserStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

  @Mock
  private PaymentRepository paymentRepository;

  @Mock
  private BookingRepository bookingRepository;

  @Mock
  private InvoiceNumberGenerator invoiceNumberGenerator;

  @Mock
  private AvailabilityCache availabilityCache;

  @Mock
  private BookingEventPublisher eventPublisher;

  private PaymentService paymentService;
  private Space space;
  private User customer;
  private Booking booking;
  private Payment payment;

  @BeforeEach
  void setUp() {
    paymentService = new PaymentService(
        paymentRepository,
        bookingRepository,
        invoiceNumberGenerator,
        availabilityCache,
        eventPublisher
    );
    space = new Space(
        "Meeting Room A",
        SpaceType.MEETING_ROOM,
        "Room for small team meetings",
        8,
        new BigDecimal("150000.00"),
        "https://example.com/room-a.jpg",
        SpaceStatus.ACTIVE
    );
    customer = new User("Jane Customer", "jane@example.com", "hashed-password", Role.CUSTOMER, UserStatus.ACTIVE);
    booking = new Booking(
        "BK-20260624-ABC123",
        customer,
        space,
        LocalDateTime.of(LocalDate.now().plusDays(7), LocalTime.of(10, 0)),
        LocalDateTime.of(LocalDate.now().plusDays(7), LocalTime.of(12, 0)),
        new BigDecimal("300000.00"),
        null
    );
    payment = new Payment("INV-20260624-ABC123", booking, customer, booking.getTotalPrice());
  }

  @Test
  void createForBookingCreatesUnpaidPayment() {
    when(invoiceNumberGenerator.generate(booking.getStartAt().toLocalDate())).thenReturn("INV-20260624-ABC123");
    when(paymentRepository.save(org.mockito.ArgumentMatchers.any(Payment.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    Payment savedPayment = paymentService.createForBooking(booking);

    assertThat(savedPayment.getStatus()).isEqualTo(PaymentStatus.UNPAID);
    assertThat(savedPayment.getAmount()).isEqualByComparingTo(new BigDecimal("300000.00"));
    assertThat(savedPayment.getBooking()).isEqualTo(booking);
  }

  @Test
  void simulateSuccessMarksPaidAndConfirmsBooking() {
    when(paymentRepository.findByIdAndCustomerId(payment.getId(), customer.getId())).thenReturn(Optional.of(payment));
    when(paymentRepository.save(payment)).thenReturn(payment);

    PaymentResponse response = paymentService.simulateSuccess(payment.getId(), customer.getId());

    assertThat(response.status()).isEqualTo(PaymentStatus.PAID);
    assertThat(booking.getStatus()).isEqualTo(BookingStatus.CONFIRMED);
    verify(bookingRepository).save(booking);
    verify(availabilityCache).evict(space.getId(), booking.getStartAt().toLocalDate());

    ArgumentCaptor<BookingEvent> eventCaptor = ArgumentCaptor.forClass(BookingEvent.class);
    verify(eventPublisher).publish(eventCaptor.capture());
    assertThat(eventCaptor.getValue().eventType()).isEqualTo(BookingEventType.BOOKING_CONFIRMED);
  }

  @Test
  void simulateFailedMarksPaymentFailedAndLeavesBookingPending() {
    when(paymentRepository.findByIdAndCustomerId(payment.getId(), customer.getId())).thenReturn(Optional.of(payment));
    when(paymentRepository.save(payment)).thenReturn(payment);

    PaymentResponse response = paymentService.simulateFailed(payment.getId(), customer.getId());

    assertThat(response.status()).isEqualTo(PaymentStatus.FAILED);
    assertThat(booking.getStatus()).isEqualTo(BookingStatus.PENDING);
  }

  @Test
  void customerCannotAccessOtherCustomersPayment() {
    when(paymentRepository.findByIdAndCustomerId(payment.getId(), customer.getId())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> paymentService.simulateSuccess(payment.getId(), customer.getId()))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("Payment not found");
  }

  @Test
  void simulateFailedRejectsPaidPayment() {
    payment.markPaid(LocalDateTime.now());
    when(paymentRepository.findByIdAndCustomerId(payment.getId(), customer.getId())).thenReturn(Optional.of(payment));

    assertThatThrownBy(() -> paymentService.simulateFailed(payment.getId(), customer.getId()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Only unpaid payments can be marked as failed");
  }
}
