package com.spacebook.coworking.availability;

import com.spacebook.coworking.availability.dto.AvailabilityResponse;
import com.spacebook.coworking.availability.dto.AvailabilityRuleRequest;
import com.spacebook.coworking.availability.dto.AvailabilityRuleResponse;
import com.spacebook.coworking.availability.dto.AvailabilitySlotResponse;
import com.spacebook.coworking.availability.dto.BlockedSlotRequest;
import com.spacebook.coworking.availability.dto.BlockedSlotResponse;
import com.spacebook.coworking.booking.Booking;
import com.spacebook.coworking.booking.BookingRepository;
import com.spacebook.coworking.booking.BookingStatus;
import com.spacebook.coworking.common.exception.BadRequestException;
import com.spacebook.coworking.common.exception.ResourceNotFoundException;
import com.spacebook.coworking.space.Space;
import com.spacebook.coworking.space.SpaceRepository;
import com.spacebook.coworking.space.SpaceStatus;
import com.spacebook.coworking.user.User;
import com.spacebook.coworking.user.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityService {

  private static final int SLOT_HOURS = 1;
  private static final List<BookingStatus> ACTIVE_BOOKING_STATUSES = List.of(
      BookingStatus.PENDING,
      BookingStatus.CONFIRMED
  );

  private final SpaceRepository spaceRepository;
  private final UserRepository userRepository;
  private final AvailabilityRuleRepository availabilityRuleRepository;
  private final BlockedSlotRepository blockedSlotRepository;
  private final BookingRepository bookingRepository;
  private final AvailabilityCache availabilityCache;

  public AvailabilityService(
      SpaceRepository spaceRepository,
      UserRepository userRepository,
      AvailabilityRuleRepository availabilityRuleRepository,
      BlockedSlotRepository blockedSlotRepository,
      BookingRepository bookingRepository,
      AvailabilityCache availabilityCache
  ) {
    this.spaceRepository = spaceRepository;
    this.userRepository = userRepository;
    this.availabilityRuleRepository = availabilityRuleRepository;
    this.blockedSlotRepository = blockedSlotRepository;
    this.bookingRepository = bookingRepository;
    this.availabilityCache = availabilityCache;
  }

  @Transactional(readOnly = true)
  public AvailabilityResponse getAvailability(UUID spaceId, LocalDate date) {
    requireActiveSpace(spaceId);

    return availabilityCache.get(spaceId, date)
        .orElseGet(() -> {
          AvailabilityResponse response = calculateAvailability(spaceId, date);
          availabilityCache.put(response);
          return response;
        });
  }

  @Transactional
  public AvailabilityRuleResponse createAvailabilityRule(UUID spaceId, AvailabilityRuleRequest request) {
    validateRuleTime(request);
    Space space = requireSpace(spaceId);

    AvailabilityRule rule = new AvailabilityRule(
        space,
        request.dayOfWeek(),
        request.startTime(),
        request.endTime(),
        request.active()
    );

    AvailabilityRule savedRule = availabilityRuleRepository.save(rule);
    availabilityCache.evictAllForSpace(spaceId);
    return AvailabilityRuleResponse.from(savedRule);
  }

  @Transactional(readOnly = true)
  public List<AvailabilityRuleResponse> listAvailabilityRules(UUID spaceId) {
    requireSpace(spaceId);
    return availabilityRuleRepository.findAllBySpaceIdOrderByDayOfWeekAscStartTimeAsc(spaceId)
        .stream()
        .map(AvailabilityRuleResponse::from)
        .toList();
  }

  @Transactional
  public AvailabilityRuleResponse updateAvailabilityRule(UUID spaceId, UUID ruleId, AvailabilityRuleRequest request) {
    validateRuleTime(request);
    requireSpace(spaceId);
    AvailabilityRule rule = availabilityRuleRepository.findById(ruleId)
        .filter(existingRule -> existingRule.getSpace().getId().equals(spaceId))
        .orElseThrow(() -> new ResourceNotFoundException("Availability rule not found"));

    rule.update(request.dayOfWeek(), request.startTime(), request.endTime(), request.active());
    AvailabilityRule savedRule = availabilityRuleRepository.save(rule);
    availabilityCache.evictAllForSpace(spaceId);
    return AvailabilityRuleResponse.from(savedRule);
  }

  @Transactional
  public void deleteAvailabilityRule(UUID spaceId, UUID ruleId) {
    requireSpace(spaceId);
    AvailabilityRule rule = availabilityRuleRepository.findById(ruleId)
        .filter(existingRule -> existingRule.getSpace().getId().equals(spaceId))
        .orElseThrow(() -> new ResourceNotFoundException("Availability rule not found"));

    availabilityRuleRepository.delete(rule);
    availabilityCache.evictAllForSpace(spaceId);
  }

  @Transactional
  public BlockedSlotResponse createBlockedSlot(UUID spaceId, BlockedSlotRequest request, UUID createdById) {
    validateBlockedSlotTime(request);
    Space space = requireSpace(spaceId);
    User createdBy = userRepository.findById(createdById)
        .orElseThrow(() -> new ResourceNotFoundException("User not found"));

    BlockedSlot blockedSlot = new BlockedSlot(
        space,
        request.startAt(),
        request.endAt(),
        trimToNull(request.reason()),
        createdBy
    );

    BlockedSlot savedBlockedSlot = blockedSlotRepository.save(blockedSlot);
    evictDatesTouchedByBlockedSlot(spaceId, request.startAt().toLocalDate(), request.endAt().toLocalDate());
    return BlockedSlotResponse.from(savedBlockedSlot);
  }

  @Transactional(readOnly = true)
  public List<BlockedSlotResponse> listBlockedSlots(UUID spaceId, LocalDate date) {
    requireSpace(spaceId);
    LocalDateTime dateStart = date.atStartOfDay();
    LocalDateTime dateEnd = date.plusDays(1).atStartOfDay();

    return blockedSlotRepository
        .findAllBySpaceIdAndStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(spaceId, dateEnd, dateStart)
        .stream()
        .map(BlockedSlotResponse::from)
        .toList();
  }

  @Transactional
  public void deleteBlockedSlot(UUID spaceId, UUID blockedSlotId) {
    requireSpace(spaceId);
    BlockedSlot blockedSlot = blockedSlotRepository.findById(blockedSlotId)
        .filter(existingBlockedSlot -> existingBlockedSlot.getSpace().getId().equals(spaceId))
        .orElseThrow(() -> new ResourceNotFoundException("Blocked slot not found"));

    blockedSlotRepository.delete(blockedSlot);
    evictDatesTouchedByBlockedSlot(
        spaceId,
        blockedSlot.getStartAt().toLocalDate(),
        blockedSlot.getEndAt().toLocalDate()
    );
  }

  private AvailabilityResponse calculateAvailability(UUID spaceId, LocalDate date) {
    Integer dayOfWeek = date.getDayOfWeek().getValue();
    List<AvailabilityRule> rules = availabilityRuleRepository
        .findAllBySpaceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(spaceId, dayOfWeek);

    if (rules.isEmpty()) {
      return new AvailabilityResponse(spaceId, date, List.of());
    }

    LocalDateTime dateStart = date.atStartOfDay();
    LocalDateTime dateEnd = date.plusDays(1).atStartOfDay();
    List<BlockedSlot> blockedSlots = blockedSlotRepository
        .findAllBySpaceIdAndStartAtLessThanAndEndAtGreaterThan(spaceId, dateEnd, dateStart);
    List<Booking> activeBookings = bookingRepository
        .findOverlappingActiveBookings(spaceId, dateStart, dateEnd, ACTIVE_BOOKING_STATUSES);

    List<AvailabilitySlotResponse> slots = new ArrayList<>();

    for (AvailabilityRule rule : rules) {
      LocalDateTime slotStart = LocalDateTime.of(date, rule.getStartTime());
      LocalDateTime ruleEnd = LocalDateTime.of(date, rule.getEndTime());

      while (!slotStart.plusHours(SLOT_HOURS).isAfter(ruleEnd)) {
        LocalDateTime slotEnd = slotStart.plusHours(SLOT_HOURS);
        boolean blocked = isBlocked(slotStart, slotEnd, blockedSlots);
        boolean booked = isBooked(slotStart, slotEnd, activeBookings);

        slots.add(new AvailabilitySlotResponse(slotStart, slotEnd, !blocked && !booked));
        slotStart = slotEnd;
      }
    }

    return new AvailabilityResponse(spaceId, date, slots);
  }

  private Space requireSpace(UUID spaceId) {
    return spaceRepository.findById(spaceId)
        .orElseThrow(() -> new ResourceNotFoundException("Space not found"));
  }

  private Space requireActiveSpace(UUID spaceId) {
    return spaceRepository.findByIdAndStatus(spaceId, SpaceStatus.ACTIVE)
        .orElseThrow(() -> new ResourceNotFoundException("Space not found"));
  }

  private boolean overlaps(LocalDateTime startA, LocalDateTime endA, LocalDateTime startB, LocalDateTime endB) {
    return startA.isBefore(endB) && endA.isAfter(startB);
  }

  private boolean isBlocked(LocalDateTime slotStart, LocalDateTime slotEnd, List<BlockedSlot> blockedSlots) {
    for (BlockedSlot blockedSlot : blockedSlots) {
      if (overlaps(slotStart, slotEnd, blockedSlot.getStartAt(), blockedSlot.getEndAt())) {
        return true;
      }
    }

    return false;
  }

  private boolean isBooked(LocalDateTime slotStart, LocalDateTime slotEnd, List<Booking> bookings) {
    for (Booking booking : bookings) {
      if (overlaps(slotStart, slotEnd, booking.getStartAt(), booking.getEndAt())) {
        return true;
      }
    }

    return false;
  }

  private void validateRuleTime(AvailabilityRuleRequest request) {
    if (!request.startTime().isBefore(request.endTime())) {
      throw new BadRequestException("Start time must be before end time");
    }
  }

  private void validateBlockedSlotTime(BlockedSlotRequest request) {
    if (!request.startAt().isBefore(request.endAt())) {
      throw new BadRequestException("Start date/time must be before end date/time");
    }
  }

  private void evictDatesTouchedByBlockedSlot(UUID spaceId, LocalDate startDate, LocalDate endDate) {
    LocalDate date = startDate;
    while (!date.isAfter(endDate)) {
      availabilityCache.evict(spaceId, date);
      date = date.plusDays(1);
    }
  }

  private String trimToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    return value.trim();
  }
}
