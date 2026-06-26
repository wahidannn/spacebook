package com.spacebook.coworking.availability;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.spacebook.coworking.availability.dto.AvailabilityRuleRequest;
import com.spacebook.coworking.availability.dto.BlockedSlotRequest;
import com.spacebook.coworking.security.JwtService;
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
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AvailabilityControllerIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private AvailabilityRuleRepository availabilityRuleRepository;

  @Autowired
  private BlockedSlotRepository blockedSlotRepository;

  @Autowired
  private SpaceRepository spaceRepository;

  @Autowired
  private UserRepository userRepository;

  @Autowired
  private PasswordEncoder passwordEncoder;

  @Autowired
  private JwtService jwtService;

  @BeforeEach
  void setUp() {
    blockedSlotRepository.deleteAll();
    availabilityRuleRepository.deleteAll();
    spaceRepository.deleteAll();
    userRepository.deleteAll();
  }

  @Test
  void publicAvailabilitySucceedsForActiveSpace() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    LocalDate date = LocalDate.of(2026, 6, 22);
    availabilityRuleRepository.save(new AvailabilityRule(
        space,
        1,
        LocalTime.of(8, 0),
        LocalTime.of(11, 0),
        true
    ));

    mockMvc.perform(get("/api/v1/spaces/{spaceId}/availability", space.getId())
            .queryParam("date", date.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.spaceId", equalTo(space.getId().toString())))
        .andExpect(jsonPath("$.date", equalTo("2026-06-22")))
        .andExpect(jsonPath("$.slots", hasSize(3)))
        .andExpect(jsonPath("$.slots[0].available", equalTo(true)));
  }

  @Test
  void publicAvailabilityReturnsNotFoundForInactiveSpace() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.INACTIVE));

    mockMvc.perform(get("/api/v1/spaces/{spaceId}/availability", space.getId())
            .queryParam("date", "2026-06-22"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message", equalTo("Space not found")));
  }

  @Test
  void adminCanCreateAvailabilityRule() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    String adminToken = tokenFor(Role.ADMIN);
    AvailabilityRuleRequest request = new AvailabilityRuleRequest(
        1,
        LocalTime.of(8, 0),
        LocalTime.of(21, 0),
        true
    );

    mockMvc.perform(post("/api/v1/admin/spaces/{spaceId}/availability-rules", space.getId())
            .header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id", notNullValue()))
        .andExpect(jsonPath("$.spaceId", equalTo(space.getId().toString())))
        .andExpect(jsonPath("$.dayOfWeek", equalTo(1)));
  }

  @Test
  void customerCannotCreateAvailabilityRule() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    String customerToken = tokenFor(Role.CUSTOMER);
    AvailabilityRuleRequest request = new AvailabilityRuleRequest(
        1,
        LocalTime.of(8, 0),
        LocalTime.of(21, 0),
        true
    );

    mockMvc.perform(post("/api/v1/admin/spaces/{spaceId}/availability-rules", space.getId())
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isForbidden());
  }

  @Test
  void adminCanListUpdateAndDeleteAvailabilityRules() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    AvailabilityRule firstRule = availabilityRuleRepository.save(new AvailabilityRule(
        space,
        2,
        LocalTime.of(10, 0),
        LocalTime.of(12, 0),
        true
    ));
    availabilityRuleRepository.save(new AvailabilityRule(
        space,
        1,
        LocalTime.of(8, 0),
        LocalTime.of(9, 0),
        true
    ));
    String adminToken = tokenFor(Role.ADMIN);
    AvailabilityRuleRequest updateRequest = new AvailabilityRuleRequest(
        3,
        LocalTime.of(9, 0),
        LocalTime.of(11, 0),
        false
    );

    mockMvc.perform(get("/api/v1/admin/spaces/{spaceId}/availability-rules", space.getId())
            .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(2)))
        .andExpect(jsonPath("$[0].dayOfWeek", equalTo(1)))
        .andExpect(jsonPath("$[1].dayOfWeek", equalTo(2)));

    mockMvc.perform(put("/api/v1/admin/spaces/{spaceId}/availability-rules/{ruleId}", space.getId(), firstRule.getId())
            .header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(updateRequest)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.dayOfWeek", equalTo(3)))
        .andExpect(jsonPath("$.startTime", equalTo("09:00:00")))
        .andExpect(jsonPath("$.active", equalTo(false)));

    mockMvc.perform(delete("/api/v1/admin/spaces/{spaceId}/availability-rules/{ruleId}", space.getId(), firstRule.getId())
            .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isNoContent());

    mockMvc.perform(get("/api/v1/admin/spaces/{spaceId}/availability-rules", space.getId())
            .header("Authorization", "Bearer " + adminToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)));
  }

  @Test
  void staffAndCustomerCannotUpdateOrDeleteAvailabilityRule() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    AvailabilityRule rule = availabilityRuleRepository.save(new AvailabilityRule(
        space,
        1,
        LocalTime.of(8, 0),
        LocalTime.of(10, 0),
        true
    ));
    AvailabilityRuleRequest request = new AvailabilityRuleRequest(1, LocalTime.of(9, 0), LocalTime.of(10, 0), true);

    mockMvc.perform(put("/api/v1/admin/spaces/{spaceId}/availability-rules/{ruleId}", space.getId(), rule.getId())
            .header("Authorization", "Bearer " + tokenFor(Role.STAFF))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isForbidden());

    mockMvc.perform(delete("/api/v1/admin/spaces/{spaceId}/availability-rules/{ruleId}", space.getId(), rule.getId())
            .header("Authorization", "Bearer " + tokenFor(Role.CUSTOMER)))
        .andExpect(status().isForbidden());
  }

  @Test
  void availabilityRuleFromAnotherSpaceReturnsNotFound() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    Space otherSpace = spaceRepository.save(space("Meeting Room B", SpaceStatus.ACTIVE));
    AvailabilityRule rule = availabilityRuleRepository.save(new AvailabilityRule(
        otherSpace,
        1,
        LocalTime.of(8, 0),
        LocalTime.of(10, 0),
        true
    ));
    AvailabilityRuleRequest request = new AvailabilityRuleRequest(1, LocalTime.of(9, 0), LocalTime.of(10, 0), true);

    mockMvc.perform(put("/api/v1/admin/spaces/{spaceId}/availability-rules/{ruleId}", space.getId(), rule.getId())
            .header("Authorization", "Bearer " + tokenFor(Role.ADMIN))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message", equalTo("Availability rule not found")));
  }

  @Test
  void staffCanCreateBlockedSlot() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    String staffToken = tokenFor(Role.STAFF);
    BlockedSlotRequest request = new BlockedSlotRequest(
        LocalDateTime.of(2026, 6, 22, 9, 0),
        LocalDateTime.of(2026, 6, 22, 10, 0),
        "Maintenance"
    );

    mockMvc.perform(post("/api/v1/staff/spaces/{spaceId}/blocked-slots", space.getId())
            .header("Authorization", "Bearer " + staffToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id", notNullValue()))
        .andExpect(jsonPath("$.spaceId", equalTo(space.getId().toString())))
        .andExpect(jsonPath("$.reason", equalTo("Maintenance")));
  }

  @Test
  void staffCanListAndDeleteBlockedSlotsForDate() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    User staff = userRepository.save(user(Role.STAFF));
    String staffToken = jwtService.generateToken(staff);
    LocalDate date = LocalDate.of(2026, 6, 22);
    BlockedSlot matchingBlockedSlot = blockedSlotRepository.save(new BlockedSlot(
        space,
        LocalDateTime.of(date, LocalTime.of(9, 0)),
        LocalDateTime.of(date, LocalTime.of(10, 0)),
        "Maintenance",
        staff
    ));
    blockedSlotRepository.save(new BlockedSlot(
        space,
        LocalDateTime.of(date.plusDays(1), LocalTime.of(9, 0)),
        LocalDateTime.of(date.plusDays(1), LocalTime.of(10, 0)),
        "Other day",
        staff
    ));

    mockMvc.perform(get("/api/v1/staff/spaces/{spaceId}/blocked-slots", space.getId())
            .header("Authorization", "Bearer " + staffToken)
            .queryParam("date", date.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].id", equalTo(matchingBlockedSlot.getId().toString())));

    mockMvc.perform(delete("/api/v1/staff/spaces/{spaceId}/blocked-slots/{blockedSlotId}", space.getId(), matchingBlockedSlot.getId())
            .header("Authorization", "Bearer " + staffToken))
        .andExpect(status().isNoContent());

    mockMvc.perform(get("/api/v1/staff/spaces/{spaceId}/blocked-slots", space.getId())
            .header("Authorization", "Bearer " + staffToken)
            .queryParam("date", date.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(0)));
  }

  @Test
  void customerCannotListOrDeleteBlockedSlots() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    User staff = userRepository.save(user(Role.STAFF));
    BlockedSlot blockedSlot = blockedSlotRepository.save(new BlockedSlot(
        space,
        LocalDateTime.of(2026, 6, 22, 9, 0),
        LocalDateTime.of(2026, 6, 22, 10, 0),
        "Maintenance",
        staff
    ));
    String customerToken = tokenFor(Role.CUSTOMER);

    mockMvc.perform(get("/api/v1/staff/spaces/{spaceId}/blocked-slots", space.getId())
            .header("Authorization", "Bearer " + customerToken)
            .queryParam("date", "2026-06-22"))
        .andExpect(status().isForbidden());

    mockMvc.perform(delete("/api/v1/staff/spaces/{spaceId}/blocked-slots/{blockedSlotId}", space.getId(), blockedSlot.getId())
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isForbidden());
  }

  @Test
  void blockedSlotFromAnotherSpaceReturnsNotFound() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    Space otherSpace = spaceRepository.save(space("Meeting Room B", SpaceStatus.ACTIVE));
    User staff = userRepository.save(user(Role.STAFF));
    BlockedSlot blockedSlot = blockedSlotRepository.save(new BlockedSlot(
        otherSpace,
        LocalDateTime.of(2026, 6, 22, 9, 0),
        LocalDateTime.of(2026, 6, 22, 10, 0),
        "Maintenance",
        staff
    ));

    mockMvc.perform(delete("/api/v1/staff/spaces/{spaceId}/blocked-slots/{blockedSlotId}", space.getId(), blockedSlot.getId())
            .header("Authorization", "Bearer " + jwtService.generateToken(staff)))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.message", equalTo("Blocked slot not found")));
  }

  @Test
  void customerCannotCreateBlockedSlot() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    String customerToken = tokenFor(Role.CUSTOMER);
    BlockedSlotRequest request = new BlockedSlotRequest(
        LocalDateTime.of(2026, 6, 22, 9, 0),
        LocalDateTime.of(2026, 6, 22, 10, 0),
        "Maintenance"
    );

    mockMvc.perform(post("/api/v1/staff/spaces/{spaceId}/blocked-slots", space.getId())
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isForbidden());
  }

  @Test
  void invalidAvailabilityRuleRequestReturnsBadRequest() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    String adminToken = tokenFor(Role.ADMIN);
    AvailabilityRuleRequest request = new AvailabilityRuleRequest(
        8,
        LocalTime.of(8, 0),
        LocalTime.of(21, 0),
        true
    );

    mockMvc.perform(post("/api/v1/admin/spaces/{spaceId}/availability-rules", space.getId())
            .header("Authorization", "Bearer " + adminToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status", equalTo(400)));
  }

  @Test
  void blockedSlotChangesAvailabilityToUnavailable() throws Exception {
    Space space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    User staff = userRepository.save(user(Role.STAFF));
    LocalDate date = LocalDate.of(2026, 6, 22);
    availabilityRuleRepository.save(new AvailabilityRule(space, 1, LocalTime.of(8, 0), LocalTime.of(11, 0), true));
    blockedSlotRepository.save(new BlockedSlot(
        space,
        LocalDateTime.of(date, LocalTime.of(9, 0)),
        LocalDateTime.of(date, LocalTime.of(10, 0)),
        "Maintenance",
        staff
    ));

    mockMvc.perform(get("/api/v1/spaces/{spaceId}/availability", space.getId())
            .queryParam("date", date.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.slots[0].available", equalTo(true)))
        .andExpect(jsonPath("$.slots[1].available", equalTo(false)))
        .andExpect(jsonPath("$.slots[2].available", equalTo(true)));
  }

  private String tokenFor(Role role) {
    User user = userRepository.save(user(role));
    return jwtService.generateToken(user);
  }

  private User user(Role role) {
    return new User(
        role.name() + " User",
        role.name().toLowerCase() + "-" + UUID.randomUUID() + "@example.com",
        passwordEncoder.encode("Password123"),
        role,
        UserStatus.ACTIVE
    );
  }

  private Space space(String name, SpaceStatus status) {
    return new Space(
        name,
        SpaceType.MEETING_ROOM,
        "Room for small team meetings",
        8,
        new BigDecimal("150000.00"),
        "https://example.com/room-a.jpg",
        status
    );
  }
}
