package com.spacebook.coworking.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spacebook.coworking.availability.AvailabilityCache;
import com.spacebook.coworking.availability.AvailabilityRule;
import com.spacebook.coworking.availability.AvailabilityRuleRepository;
import com.spacebook.coworking.availability.BlockedSlot;
import com.spacebook.coworking.availability.BlockedSlotRepository;
import com.spacebook.coworking.booking.dto.BookingRequest;
import com.spacebook.coworking.booking.dto.BookingResponse;
import com.spacebook.coworking.booking.dto.StaffBookingSearchRequest;
import com.spacebook.coworking.booking.event.BookingEvent;
import com.spacebook.coworking.booking.event.BookingEventPublisher;
import com.spacebook.coworking.booking.event.BookingEventType;
import com.spacebook.coworking.common.exception.BadRequestException;
import com.spacebook.coworking.common.exception.ResourceNotFoundException;
import com.spacebook.coworking.payment.Payment;
import com.spacebook.coworking.payment.PaymentRepository;
import com.spacebook.coworking.payment.PaymentService;
import com.spacebook.coworking.payment.PaymentStatus;
import com.spacebook.coworking.space.Space;
import com.spacebook.coworking.space.SpaceRepository;
import com.spacebook.coworking.space.SpaceStatus;
import com.spacebook.coworking.space.SpaceType;
import com.spacebook.coworking.user.Role;
import com.spacebook.coworking.user.User;
import com.spacebook.coworking.user.UserRepository;
import com.spacebook.coworking.user.UserStatus;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BookingServiceTest {

  @Mock
  private BookingRepository bookingRepository;

  @Mock
  private BookingCodeGenerator bookingCodeGenerator;

  @Mock
  private SpaceRepository spaceRepository;

  @Mock
  private UserRepository userRepository;

  @Mock
  private AvailabilityRuleRepository availabilityRuleRepository;

  @Mock
  private BlockedSlotRepository blockedSlotRepository;

  @Mock
  private AvailabilityCache availabilityCache;

  @Mock
  private BookingEventPublisher eventPublisher;

  @Mock
  private PaymentRepository paymentRepository;

  @Mock
  private PaymentService paymentService;

  private BookingService bookingService;
  private Space space;
  private User customer;
  private LocalDate bookingDate;
  private LocalDateTime startAt;
  private LocalDateTime endAt;

  @BeforeEach
  void setUp() {
    bookingService = new BookingService(
        bookingRepository,
        bookingCodeGenerator,
        spaceRepository,
        userRepository,
        availabilityRuleRepository,
        blockedSlotRepository,
        availabilityCache,
        eventPublisher,
        paymentRepository,
        paymentService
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
    bookingDate = LocalDate.now().plusDays(7);
    startAt = LocalDateTime.of(bookingDate, LocalTime.of(10, 0));
    endAt = LocalDateTime.of(bookingDate, LocalTime.of(12, 0));
  }

  @Test
  void createBookingSucceedsWithValidAvailability() {
    stubValidCreate();
    when(bookingRepository.existsOverlappingActiveBooking(
        space.getId(),
        startAt,
        endAt,
        List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)
    )).thenReturn(false);
    when(bookingCodeGenerator.generate(bookingDate)).thenReturn("BK-20260624-ABC123");
    when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));
    when(paymentService.createForBooking(any(Booking.class))).thenAnswer(invocation -> {
      Booking booking = invocation.getArgument(0);
      return new Payment("INV-20260624-ABC123", booking, booking.getCustomer(), booking.getTotalPrice());
    });

    BookingResponse response = bookingService.createBooking(request(startAt, endAt), customer.getId());

    assertThat(response.status()).isEqualTo(BookingStatus.PENDING);
    assertThat(response.paymentStatus()).isEqualTo(PaymentStatus.UNPAID);
    assertThat(response.totalPrice()).isEqualByComparingTo(new BigDecimal("300000.00"));
    verify(paymentService).createForBooking(any(Booking.class));
    verify(availabilityCache).evict(space.getId(), bookingDate);

    ArgumentCaptor<BookingEvent> eventCaptor = ArgumentCaptor.forClass(BookingEvent.class);
    verify(eventPublisher).publish(eventCaptor.capture());
    assertThat(eventCaptor.getValue().eventType()).isEqualTo(BookingEventType.BOOKING_CREATED);
  }

  @Test
  void createBookingRejectsOverlapWithActiveBooking() {
    stubValidCreate();
    when(bookingRepository.existsOverlappingActiveBooking(
        eq(space.getId()),
        eq(startAt),
        eq(endAt),
        eq(List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED))
    )).thenReturn(true);

    assertThatThrownBy(() -> bookingService.createBooking(request(startAt, endAt), customer.getId()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Booking time overlaps an active booking");
  }

  @Test
  void createBookingRejectsInactiveSpace() {
    when(spaceRepository.findByIdAndStatus(space.getId(), SpaceStatus.ACTIVE)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> bookingService.createBooking(request(startAt, endAt), customer.getId()))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("Space not found");
  }

  @Test
  void createBookingRejectsBlockedSlotOverlap() {
    stubValidCreate();
    when(blockedSlotRepository.findAllBySpaceIdAndStartAtLessThanAndEndAtGreaterThan(space.getId(), endAt, startAt))
        .thenReturn(List.of(new BlockedSlot(space, startAt, endAt, "Maintenance", customer)));

    assertThatThrownBy(() -> bookingService.createBooking(request(startAt, endAt), customer.getId()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Booking time overlaps a blocked slot");
  }

  @Test
  void createBookingRejectsOutsideAvailabilityRule() {
    when(spaceRepository.findByIdAndStatus(space.getId(), SpaceStatus.ACTIVE)).thenReturn(Optional.of(space));
    when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
    when(availabilityRuleRepository.findAllBySpaceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(
        space.getId(),
        bookingDate.getDayOfWeek().getValue()
    )).thenReturn(List.of());

    assertThatThrownBy(() -> bookingService.createBooking(request(startAt, endAt), customer.getId()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Booking time is outside availability rules");
  }

  @Test
  void createBookingRejectsNonHourAlignedTime() {
    LocalDateTime unalignedStart = startAt.plusMinutes(30);

    assertThatThrownBy(() -> bookingService.createBooking(request(unalignedStart, endAt), customer.getId()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Booking time must be aligned to exact hour");
  }

  @Test
  void createBookingRejectsDurationUnderOneHourOrOverEightHours() {
    assertThatThrownBy(() -> bookingService.createBooking(request(startAt, startAt), customer.getId()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Start date/time must be before end date/time");

    assertThatThrownBy(() -> bookingService.createBooking(request(startAt, startAt.plusHours(9)), customer.getId()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Booking duration must be between 1 and 8 hours");
  }

  @Test
  void cancelRequiresOwnerValidStatusAndFutureStart() {
    Booking booking = new Booking("BK-20260624-ABC123", customer, space, startAt, endAt, BigDecimal.TEN, null);
    when(bookingRepository.findByIdAndCustomerId(booking.getId(), customer.getId())).thenReturn(Optional.of(booking));
    when(bookingRepository.save(booking)).thenReturn(booking);

    BookingResponse response = bookingService.cancelMyBooking(booking.getId(), customer.getId());

    assertThat(response.status()).isEqualTo(BookingStatus.CANCELLED);
    assertThat(response.cancelledAt()).isNotNull();
    verify(availabilityCache).evict(space.getId(), bookingDate);

    ArgumentCaptor<BookingEvent> eventCaptor = ArgumentCaptor.forClass(BookingEvent.class);
    verify(eventPublisher).publish(eventCaptor.capture());
    assertThat(eventCaptor.getValue().eventType()).isEqualTo(BookingEventType.BOOKING_CANCELLED);
  }

  @Test
  void cancelRejectsNonOwner() {
    UUID bookingId = UUID.randomUUID();
    when(bookingRepository.findByIdAndCustomerId(bookingId, customer.getId())).thenReturn(Optional.empty());

    assertThatThrownBy(() -> bookingService.cancelMyBooking(bookingId, customer.getId()))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("Booking not found");
  }

  @Test
  void cancelRejectsPaidBooking() {
    Booking booking = new Booking("BK-20260624-ABC123", customer, space, startAt, endAt, BigDecimal.TEN, null);
    Payment payment = new Payment("INV-20260624-ABC123", booking, customer, BigDecimal.TEN);
    payment.markPaid(LocalDateTime.now());
    when(bookingRepository.findByIdAndCustomerId(booking.getId(), customer.getId())).thenReturn(Optional.of(booking));
    when(paymentRepository.findByBookingId(booking.getId())).thenReturn(Optional.of(payment));

    assertThatThrownBy(() -> bookingService.cancelMyBooking(booking.getId(), customer.getId()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Paid bookings cannot be cancelled in MVP");
  }

  @Test
  void staffConfirmRejectsUnpaidBooking() {
    Booking booking = new Booking("BK-20260624-ABC123", customer, space, startAt, endAt, BigDecimal.TEN, null);
    Payment payment = new Payment("INV-20260624-ABC123", booking, customer, BigDecimal.TEN);
    when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));
    when(paymentRepository.findByBookingId(booking.getId())).thenReturn(Optional.of(payment));

    assertThatThrownBy(() -> bookingService.confirmBooking(booking.getId()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Booking payment must be paid before confirmation");
  }

  @Test
  void staffSearchRejectsInvalidPageAndSize() {
    StaffBookingSearchRequest invalidPage = new StaffBookingSearchRequest(null, null, null, null, null, -1, 20);
    StaffBookingSearchRequest invalidSize = new StaffBookingSearchRequest(null, null, null, null, null, 0, 101);

    assertThatThrownBy(() -> bookingService.searchStaffBookings(invalidPage))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Page must be greater than or equal to 0");
    assertThatThrownBy(() -> bookingService.searchStaffBookings(invalidSize))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Size must be between 1 and 100");
  }

  @Test
  void staffDetailReturnsNotFoundWhenBookingDoesNotExist() {
    UUID bookingId = UUID.randomUUID();
    when(bookingRepository.findById(bookingId)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> bookingService.getStaffBooking(bookingId))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("Booking not found");
  }

  @Test
  void staffTransitionsAcceptValidAndRejectInvalidTransitions() {
    Booking booking = new Booking("BK-20260624-ABC123", customer, space, startAt, endAt, BigDecimal.TEN, null);
    when(bookingRepository.findById(booking.getId())).thenReturn(Optional.of(booking));
    when(bookingRepository.save(booking)).thenReturn(booking);
    Payment payment = new Payment("INV-20260624-ABC123", booking, customer, BigDecimal.TEN);
    payment.markPaid(LocalDateTime.now());
    when(paymentRepository.findByBookingId(booking.getId())).thenReturn(Optional.of(payment));

    BookingResponse confirmed = bookingService.confirmBooking(booking.getId());
    BookingResponse completed = bookingService.completeBooking(booking.getId());

    assertThat(confirmed.status()).isEqualTo(BookingStatus.CONFIRMED);
    assertThat(completed.status()).isEqualTo(BookingStatus.COMPLETED);
    assertThatThrownBy(() -> bookingService.markNoShow(booking.getId()))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Only confirmed bookings can be marked as no-show");
  }

  private void stubValidCreate() {
    when(spaceRepository.findByIdAndStatus(space.getId(), SpaceStatus.ACTIVE)).thenReturn(Optional.of(space));
    when(userRepository.findById(customer.getId())).thenReturn(Optional.of(customer));
    when(availabilityRuleRepository.findAllBySpaceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(
        space.getId(),
        bookingDate.getDayOfWeek().getValue()
    )).thenReturn(List.of(new AvailabilityRule(
        space,
        bookingDate.getDayOfWeek().getValue(),
        LocalTime.of(8, 0),
        LocalTime.of(18, 0),
        true
    )));
    when(blockedSlotRepository.findAllBySpaceIdAndStartAtLessThanAndEndAtGreaterThan(space.getId(), endAt, startAt))
        .thenReturn(List.of());
  }

  private BookingRequest request(LocalDateTime start, LocalDateTime end) {
    return new BookingRequest(space.getId(), start, end, "Bring HDMI cable");
  }
}
