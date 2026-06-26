package com.spacebook.coworking.booking;

import com.spacebook.coworking.availability.AvailabilityCache;
import com.spacebook.coworking.availability.AvailabilityRule;
import com.spacebook.coworking.availability.AvailabilityRuleRepository;
import com.spacebook.coworking.availability.BlockedSlot;
import com.spacebook.coworking.availability.BlockedSlotRepository;
import com.spacebook.coworking.booking.dto.BookingRequest;
import com.spacebook.coworking.booking.dto.BookingResponse;
import com.spacebook.coworking.booking.dto.CustomerBookingSearchRequest;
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
import com.spacebook.coworking.user.User;
import com.spacebook.coworking.user.UserRepository;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookingService {

  private static final List<BookingStatus> ACTIVE_STATUSES = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);
  private static final int MIN_DURATION_HOURS = 1;
  private static final int MAX_DURATION_HOURS = 8;
  private static final int MAX_PAGE_SIZE = 100;

  private final BookingRepository bookingRepository;
  private final BookingCodeGenerator bookingCodeGenerator;
  private final SpaceRepository spaceRepository;
  private final UserRepository userRepository;
  private final AvailabilityRuleRepository availabilityRuleRepository;
  private final BlockedSlotRepository blockedSlotRepository;
  private final AvailabilityCache availabilityCache;
  private final BookingEventPublisher eventPublisher;
  private final PaymentRepository paymentRepository;
  private final PaymentService paymentService;

  public BookingService(
      BookingRepository bookingRepository,
      BookingCodeGenerator bookingCodeGenerator,
      SpaceRepository spaceRepository,
      UserRepository userRepository,
      AvailabilityRuleRepository availabilityRuleRepository,
      BlockedSlotRepository blockedSlotRepository,
      AvailabilityCache availabilityCache,
      BookingEventPublisher eventPublisher,
      PaymentRepository paymentRepository,
      PaymentService paymentService
  ) {
    this.bookingRepository = bookingRepository;
    this.bookingCodeGenerator = bookingCodeGenerator;
    this.spaceRepository = spaceRepository;
    this.userRepository = userRepository;
    this.availabilityRuleRepository = availabilityRuleRepository;
    this.blockedSlotRepository = blockedSlotRepository;
    this.availabilityCache = availabilityCache;
    this.eventPublisher = eventPublisher;
    this.paymentRepository = paymentRepository;
    this.paymentService = paymentService;
  }

  @Transactional
  public BookingResponse createBooking(BookingRequest request, UUID customerId) {
    validateBookingTime(request.startAt(), request.endAt());

    Space space = spaceRepository.findByIdAndStatus(request.spaceId(), SpaceStatus.ACTIVE)
        .orElseThrow(() -> new ResourceNotFoundException("Space not found"));
    User customer = userRepository.findById(customerId)
        .orElseThrow(() -> new ResourceNotFoundException("User not found"));

    validateAvailabilityCoverage(space.getId(), request.startAt(), request.endAt());
    validateNoBlockedSlot(space.getId(), request.startAt(), request.endAt());
    validateNoBookingOverlap(space.getId(), request.startAt(), request.endAt());

    long durationHours = Duration.between(request.startAt(), request.endAt()).toHours();
    BigDecimal totalPrice = space.getPricePerHour().multiply(BigDecimal.valueOf(durationHours));
    Booking booking = new Booking(
        bookingCodeGenerator.generate(request.startAt().toLocalDate()),
        customer,
        space,
        request.startAt(),
        request.endAt(),
        totalPrice,
        trimToNull(request.notes())
    );

    Booking savedBooking = bookingRepository.save(booking);
    Payment payment = paymentService.createForBooking(savedBooking);
    evictAvailability(savedBooking);
    publish(savedBooking, BookingEventType.BOOKING_CREATED);
    return BookingResponse.from(savedBooking, payment.getStatus());
  }

  @Transactional(readOnly = true)
  public Page<BookingResponse> searchMyBookings(CustomerBookingSearchRequest request) {
    validatePageRequest(request.page(), request.size());
    validateDateRange(request.dateFrom(), request.dateTo());

    CustomerBookingView view = request.view() == null ? CustomerBookingView.ALL : request.view();
    Specification<Booking> specification = BookingSpecifications.belongsToCustomer(request.customerId())
        .and(BookingSpecifications.matchesCustomerView(view, LocalDateTime.now()))
        .and(BookingSpecifications.hasStatus(request.status()))
        .and(BookingSpecifications.hasPaymentStatus(request.paymentStatus()))
        .and(BookingSpecifications.startAtBetween(request.dateFrom(), request.dateTo()));

    Sort.Direction direction = view == CustomerBookingView.UPCOMING ? Sort.Direction.ASC : Sort.Direction.DESC;
    PageRequest pageRequest = PageRequest.of(
        request.page(),
        request.size(),
        Sort.by(direction, "startAt")
    );
    return bookingRepository.findAll(specification, pageRequest)
        .map(this::toResponse);
  }

  @Transactional(readOnly = true)
  public BookingResponse getMyBooking(UUID bookingId, UUID customerId) {
    return toResponse(requireCustomerBooking(bookingId, customerId));
  }

  @Transactional
  public BookingResponse cancelMyBooking(UUID bookingId, UUID customerId) {
    Booking booking = requireCustomerBooking(bookingId, customerId);
    rejectCancelIfPaid(booking);
    booking.cancel(LocalDateTime.now());
    Booking savedBooking = bookingRepository.save(booking);
    evictAvailability(savedBooking);
    publish(savedBooking, BookingEventType.BOOKING_CANCELLED);
    return toResponse(savedBooking);
  }

  @Transactional(readOnly = true)
  public List<BookingResponse> getTodayBookings() {
    LocalDate today = LocalDate.now();
    return bookingRepository.findAllByStartAtGreaterThanEqualAndStartAtLessThanOrderByStartAtAsc(
            today.atStartOfDay(),
            today.plusDays(1).atStartOfDay()
        )
        .stream()
        .map(this::toResponse)
        .toList();
  }

  @Transactional(readOnly = true)
  public Page<BookingResponse> searchStaffBookings(StaffBookingSearchRequest request) {
    validatePageRequest(request.page(), request.size());
    Specification<Booking> specification = BookingSpecifications.startAtOnDate(request.date())
        .and(BookingSpecifications.hasStatus(request.status()))
        .and(BookingSpecifications.hasPaymentStatus(request.paymentStatus()))
        .and(BookingSpecifications.hasSpace(request.spaceId()))
        .and(BookingSpecifications.hasBookingCode(request.bookingCode()));

    PageRequest pageRequest = PageRequest.of(
        request.page(),
        request.size(),
        Sort.by(Sort.Direction.DESC, "startAt")
    );
    return bookingRepository.findAll(specification, pageRequest)
        .map(this::toResponse);
  }

  @Transactional(readOnly = true)
  public BookingResponse getStaffBooking(UUID bookingId) {
    return toResponse(requireBooking(bookingId));
  }

  @Transactional
  public BookingResponse confirmBooking(UUID bookingId) {
    Booking booking = requireBooking(bookingId);
    requirePaidPayment(booking);
    booking.confirm();
    Booking savedBooking = bookingRepository.save(booking);
    evictAvailability(savedBooking);
    publish(savedBooking, BookingEventType.BOOKING_CONFIRMED);
    return toResponse(savedBooking);
  }

  @Transactional
  public BookingResponse completeBooking(UUID bookingId) {
    Booking booking = requireBooking(bookingId);
    booking.complete();
    Booking savedBooking = bookingRepository.save(booking);
    evictAvailability(savedBooking);
    publish(savedBooking, BookingEventType.BOOKING_COMPLETED);
    return toResponse(savedBooking);
  }

  @Transactional
  public BookingResponse markNoShow(UUID bookingId) {
    Booking booking = requireBooking(bookingId);
    booking.markNoShow();
    Booking savedBooking = bookingRepository.save(booking);
    evictAvailability(savedBooking);
    publish(savedBooking, BookingEventType.BOOKING_NO_SHOW);
    return toResponse(savedBooking);
  }

  private BookingResponse toResponse(Booking booking) {
    PaymentStatus paymentStatus = paymentRepository.findByBookingId(booking.getId())
        .map(Payment::getStatus)
        .orElse(null);
    return BookingResponse.from(booking, paymentStatus);
  }

  private Booking requireBooking(UUID bookingId) {
    return bookingRepository.findById(bookingId)
        .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
  }

  private Booking requireCustomerBooking(UUID bookingId, UUID customerId) {
    return bookingRepository.findByIdAndCustomerId(bookingId, customerId)
        .orElseThrow(() -> new ResourceNotFoundException("Booking not found"));
  }

  private void validateBookingTime(LocalDateTime startAt, LocalDateTime endAt) {
    if (!isHourAligned(startAt) || !isHourAligned(endAt)) {
      throw new BadRequestException("Booking time must be aligned to exact hour");
    }
    if (!startAt.isBefore(endAt)) {
      throw new BadRequestException("Start date/time must be before end date/time");
    }
    if (startAt.isBefore(LocalDateTime.now())) {
      throw new BadRequestException("Booking start time cannot be in the past");
    }
    if (!startAt.toLocalDate().equals(endAt.toLocalDate())) {
      throw new BadRequestException("Booking must start and end on the same date");
    }

    long durationHours = Duration.between(startAt, endAt).toHours();
    if (durationHours < MIN_DURATION_HOURS || durationHours > MAX_DURATION_HOURS) {
      throw new BadRequestException("Booking duration must be between 1 and 8 hours");
    }
  }

  private void validatePageRequest(int page, int size) {
    if (page < 0) {
      throw new BadRequestException("Page must be greater than or equal to 0");
    }
    if (size < 1 || size > MAX_PAGE_SIZE) {
      throw new BadRequestException("Size must be between 1 and 100");
    }
  }

  private void validateDateRange(LocalDate dateFrom, LocalDate dateTo) {
    if (dateFrom != null && dateTo != null && dateFrom.isAfter(dateTo)) {
      throw new BadRequestException("Date from must be before or equal to date to");
    }
  }

  private boolean isHourAligned(LocalDateTime dateTime) {
    return dateTime.getMinute() == 0 && dateTime.getSecond() == 0 && dateTime.getNano() == 0;
  }

  private void validateAvailabilityCoverage(UUID spaceId, LocalDateTime startAt, LocalDateTime endAt) {
    LocalDateTime slotStart = startAt;
    while (slotStart.isBefore(endAt)) {
      LocalDateTime slotEnd = slotStart.plusHours(1);
      List<AvailabilityRule> rules = availabilityRuleRepository
          .findAllBySpaceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(spaceId, slotStart.getDayOfWeek().getValue());

      LocalTime requestStart = slotStart.toLocalTime();
      LocalTime requestEnd = slotEnd.toLocalTime();
      boolean covered = rules.stream()
          .anyMatch(rule -> !rule.getStartTime().isAfter(requestStart) && !rule.getEndTime().isBefore(requestEnd));

      if (!covered) {
        throw new BadRequestException("Booking time is outside availability rules");
      }

      slotStart = slotEnd;
    }
  }

  private void validateNoBlockedSlot(UUID spaceId, LocalDateTime startAt, LocalDateTime endAt) {
    List<BlockedSlot> blockedSlots = blockedSlotRepository
        .findAllBySpaceIdAndStartAtLessThanAndEndAtGreaterThan(spaceId, endAt, startAt);
    if (!blockedSlots.isEmpty()) {
      throw new BadRequestException("Booking time overlaps a blocked slot");
    }
  }

  private void validateNoBookingOverlap(UUID spaceId, LocalDateTime startAt, LocalDateTime endAt) {
    if (bookingRepository.existsOverlappingActiveBooking(spaceId, startAt, endAt, ACTIVE_STATUSES)) {
      throw new BadRequestException("Booking time overlaps an active booking");
    }
  }

  private void rejectCancelIfPaid(Booking booking) {
    paymentRepository.findByBookingId(booking.getId())
        .filter(payment -> payment.getStatus() == PaymentStatus.PAID)
        .ifPresent(payment -> {
          throw new BadRequestException("Paid bookings cannot be cancelled in MVP");
        });
  }

  private void requirePaidPayment(Booking booking) {
    Payment payment = paymentRepository.findByBookingId(booking.getId())
        .orElseThrow(() -> new BadRequestException("Booking payment is required before confirmation"));
    if (payment.getStatus() != PaymentStatus.PAID) {
      throw new BadRequestException("Booking payment must be paid before confirmation");
    }
  }

  private void evictAvailability(Booking booking) {
    availabilityCache.evict(booking.getSpace().getId(), booking.getStartAt().toLocalDate());
  }

  private void publish(Booking booking, BookingEventType eventType) {
    eventPublisher.publish(BookingEvent.of(
        eventType,
        booking.getId(),
        booking.getCustomer().getId(),
        booking.getSpace().getId()
    ));
  }

  private String trimToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    return value.trim();
  }
}
