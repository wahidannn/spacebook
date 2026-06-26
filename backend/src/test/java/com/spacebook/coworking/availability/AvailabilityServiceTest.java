package com.spacebook.coworking.availability;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spacebook.coworking.availability.dto.AvailabilityResponse;
import com.spacebook.coworking.availability.dto.AvailabilityRuleRequest;
import com.spacebook.coworking.availability.dto.BlockedSlotRequest;
import com.spacebook.coworking.booking.BookingRepository;
import com.spacebook.coworking.booking.BookingStatus;
import com.spacebook.coworking.common.exception.BadRequestException;
import com.spacebook.coworking.common.exception.ResourceNotFoundException;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

  @Mock
  private SpaceRepository spaceRepository;

  @Mock
  private UserRepository userRepository;

  @Mock
  private AvailabilityRuleRepository availabilityRuleRepository;

  @Mock
  private BlockedSlotRepository blockedSlotRepository;

  @Mock
  private BookingRepository bookingRepository;

  @Mock
  private AvailabilityCache availabilityCache;

  private AvailabilityService availabilityService;

  @BeforeEach
  void setUp() {
    availabilityService = new AvailabilityService(
        spaceRepository,
        userRepository,
        availabilityRuleRepository,
        blockedSlotRepository,
        bookingRepository,
        availabilityCache
    );
  }

  @Test
  void noRuleReturnsEmptySlots() {
    UUID spaceId = UUID.randomUUID();
    LocalDate date = LocalDate.of(2026, 6, 22);
    Space space = space();
    when(spaceRepository.findByIdAndStatus(spaceId, SpaceStatus.ACTIVE)).thenReturn(Optional.of(space));
    when(availabilityCache.get(spaceId, date)).thenReturn(Optional.empty());
    when(availabilityRuleRepository.findAllBySpaceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(spaceId, 1))
        .thenReturn(List.of());

    AvailabilityResponse response = availabilityService.getAvailability(spaceId, date);

    assertThat(response.slots()).isEmpty();
    verify(availabilityCache).put(response);
  }

  @Test
  void ruleFromEightToElevenCreatesThreeHourlySlots() {
    UUID spaceId = UUID.randomUUID();
    LocalDate date = LocalDate.of(2026, 6, 22);
    Space space = space();
    AvailabilityRule rule = new AvailabilityRule(space, 1, LocalTime.of(8, 0), LocalTime.of(11, 0), true);

    when(spaceRepository.findByIdAndStatus(spaceId, SpaceStatus.ACTIVE)).thenReturn(Optional.of(space));
    when(availabilityCache.get(spaceId, date)).thenReturn(Optional.empty());
    when(availabilityRuleRepository.findAllBySpaceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(spaceId, 1))
        .thenReturn(List.of(rule));
    when(blockedSlotRepository.findAllBySpaceIdAndStartAtLessThanAndEndAtGreaterThan(
        spaceId,
        date.plusDays(1).atStartOfDay(),
        date.atStartOfDay()
    )).thenReturn(List.of());
    when(bookingRepository.findOverlappingActiveBookings(
        spaceId,
        date.atStartOfDay(),
        date.plusDays(1).atStartOfDay(),
        List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)
    )).thenReturn(List.of());

    AvailabilityResponse response = availabilityService.getAvailability(spaceId, date);

    assertThat(response.slots()).hasSize(3);
    assertThat(response.slots()).allMatch(slot -> slot.available());
    assertThat(response.slots().get(0).startAt()).isEqualTo(LocalDateTime.of(date, LocalTime.of(8, 0)));
    assertThat(response.slots().get(response.slots().size() - 1).endAt())
        .isEqualTo(LocalDateTime.of(date, LocalTime.of(11, 0)));
  }

  @Test
  void blockedSlotMakesOverlappingSlotUnavailable() {
    UUID spaceId = UUID.randomUUID();
    LocalDate date = LocalDate.of(2026, 6, 22);
    Space space = space();
    User staff = user(Role.STAFF);
    AvailabilityRule rule = new AvailabilityRule(space, 1, LocalTime.of(8, 0), LocalTime.of(11, 0), true);
    BlockedSlot blockedSlot = new BlockedSlot(
        space,
        LocalDateTime.of(date, LocalTime.of(9, 0)),
        LocalDateTime.of(date, LocalTime.of(10, 0)),
        "Maintenance",
        staff
    );

    when(spaceRepository.findByIdAndStatus(spaceId, SpaceStatus.ACTIVE)).thenReturn(Optional.of(space));
    when(availabilityCache.get(spaceId, date)).thenReturn(Optional.empty());
    when(availabilityRuleRepository.findAllBySpaceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(spaceId, 1))
        .thenReturn(List.of(rule));
    when(blockedSlotRepository.findAllBySpaceIdAndStartAtLessThanAndEndAtGreaterThan(
        spaceId,
        date.plusDays(1).atStartOfDay(),
        date.atStartOfDay()
    )).thenReturn(List.of(blockedSlot));
    when(bookingRepository.findOverlappingActiveBookings(
        spaceId,
        date.atStartOfDay(),
        date.plusDays(1).atStartOfDay(),
        List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)
    )).thenReturn(List.of());

    AvailabilityResponse response = availabilityService.getAvailability(spaceId, date);

    assertThat(response.slots()).extracting("available").containsExactly(true, false, true);
  }

  @Test
  void inactiveSpaceReturnsNotFound() {
    UUID spaceId = UUID.randomUUID();
    LocalDate date = LocalDate.of(2026, 6, 22);
    when(spaceRepository.findByIdAndStatus(spaceId, SpaceStatus.ACTIVE)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> availabilityService.getAvailability(spaceId, date))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("Space not found");
  }

  @Test
  void createRuleRejectsInvalidTimeRange() {
    UUID spaceId = UUID.randomUUID();
    AvailabilityRuleRequest request = new AvailabilityRuleRequest(1, LocalTime.of(10, 0), LocalTime.of(10, 0), true);

    assertThatThrownBy(() -> availabilityService.createAvailabilityRule(spaceId, request))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Start time must be before end time");
  }

  @Test
  void createBlockedSlotEvictsTouchedDates() {
    UUID spaceId = UUID.randomUUID();
    UUID staffId = UUID.randomUUID();
    Space space = space();
    User staff = user(Role.STAFF);
    LocalDate date = LocalDate.of(2026, 6, 22);
    BlockedSlotRequest request = new BlockedSlotRequest(
        LocalDateTime.of(date, LocalTime.of(23, 0)),
        LocalDateTime.of(date.plusDays(1), LocalTime.of(1, 0)),
        "Maintenance"
    );

    when(spaceRepository.findById(spaceId)).thenReturn(Optional.of(space));
    when(userRepository.findById(staffId)).thenReturn(Optional.of(staff));
    when(blockedSlotRepository.save(org.mockito.ArgumentMatchers.any(BlockedSlot.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    availabilityService.createBlockedSlot(spaceId, request, staffId);

    verify(availabilityCache).evict(spaceId, date);
    verify(availabilityCache).evict(spaceId, date.plusDays(1));
  }

  private Space space() {
    return new Space(
        "Meeting Room A",
        SpaceType.MEETING_ROOM,
        "Room for small team meetings",
        8,
        new BigDecimal("150000.00"),
        "https://example.com/room-a.jpg",
        SpaceStatus.ACTIVE
    );
  }

  private User user(Role role) {
    return new User(
        role.name() + " User",
        role.name().toLowerCase() + "@example.com",
        "hashed-password",
        role,
        UserStatus.ACTIVE
    );
  }
}
