package com.spacebook.coworking.payment;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.spacebook.coworking.availability.AvailabilityRule;
import com.spacebook.coworking.availability.AvailabilityRuleRepository;
import com.spacebook.coworking.availability.BlockedSlotRepository;
import com.spacebook.coworking.booking.BookingRepository;
import com.spacebook.coworking.booking.dto.BookingRequest;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PaymentControllerIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private PaymentRepository paymentRepository;

  @Autowired
  private BookingRepository bookingRepository;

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

  private User customer;
  private User otherCustomer;
  private User staff;
  private Space space;
  private LocalDate bookingDate;

  @BeforeEach
  void setUp() {
    cleanDatabase();

    customer = userRepository.save(user("Jane Customer", Role.CUSTOMER));
    otherCustomer = userRepository.save(user("John Customer", Role.CUSTOMER));
    staff = userRepository.save(user("Sam Staff", Role.STAFF));
    space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    bookingDate = LocalDate.now().plusDays(7);
    availabilityRuleRepository.save(new AvailabilityRule(
        space,
        bookingDate.getDayOfWeek().getValue(),
        LocalTime.of(8, 0),
        LocalTime.of(18, 0),
        true
    ));
  }

  @AfterEach
  void tearDown() {
    cleanDatabase();
  }

  @Test
  void customerCanViewPaymentForOwnBooking() throws Exception {
    String customerToken = tokenFor(customer);
    JsonNode booking = createBooking(customerToken, 10, 11);
    String bookingId = booking.get("id").asText();

    mockMvc.perform(get("/api/v1/bookings/{bookingId}/payment", bookingId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id", notNullValue()))
        .andExpect(jsonPath("$.bookingId", equalTo(bookingId)))
        .andExpect(jsonPath("$.status", equalTo("UNPAID")))
        .andExpect(jsonPath("$.amount", equalTo(150000.00)));

    mockMvc.perform(get("/api/v1/payments/my")
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].bookingId", equalTo(bookingId)));
  }

  @Test
  void customerCanSimulateSuccessAndBookingBecomesConfirmed() throws Exception {
    String customerToken = tokenFor(customer);
    JsonNode booking = createBooking(customerToken, 10, 11);
    String bookingId = booking.get("id").asText();
    String paymentId = getPaymentId(bookingId, customerToken);

    mockMvc.perform(post("/api/v1/payments/{paymentId}/simulate-success", paymentId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", equalTo("PAID")))
        .andExpect(jsonPath("$.method", equalTo("SIMULATION")))
        .andExpect(jsonPath("$.paidAt", notNullValue()));

    mockMvc.perform(get("/api/v1/bookings/{bookingId}", bookingId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", equalTo("CONFIRMED")))
        .andExpect(jsonPath("$.paymentStatus", equalTo("PAID")));
  }

  @Test
  void customerCanSimulateFailedAndBookingStaysPending() throws Exception {
    String customerToken = tokenFor(customer);
    JsonNode booking = createBooking(customerToken, 10, 11);
    String bookingId = booking.get("id").asText();
    String paymentId = getPaymentId(bookingId, customerToken);

    mockMvc.perform(post("/api/v1/payments/{paymentId}/simulate-failed", paymentId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", equalTo("FAILED")))
        .andExpect(jsonPath("$.method", equalTo("SIMULATION")))
        .andExpect(jsonPath("$.failedAt", notNullValue()));

    mockMvc.perform(get("/api/v1/bookings/{bookingId}", bookingId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", equalTo("PENDING")))
        .andExpect(jsonPath("$.paymentStatus", equalTo("FAILED")));
  }

  @Test
  void customerCannotAccessOtherCustomersPayment() throws Exception {
    String otherToken = tokenFor(otherCustomer);
    JsonNode otherBooking = createBooking(otherToken, 10, 11);
    String otherBookingId = otherBooking.get("id").asText();
    String otherPaymentId = getPaymentId(otherBookingId, otherToken);
    String customerToken = tokenFor(customer);

    mockMvc.perform(get("/api/v1/bookings/{bookingId}/payment", otherBookingId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isNotFound());

    mockMvc.perform(post("/api/v1/payments/{paymentId}/simulate-success", otherPaymentId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isNotFound());
  }

  @Test
  void staffCanViewTodayPayments() throws Exception {
    createBooking(tokenFor(customer), 10, 11);

    mockMvc.perform(get("/api/v1/staff/payments/today")
            .header("Authorization", "Bearer " + tokenFor(staff)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].status", equalTo("UNPAID")));
  }

  @Test
  void customerCannotAccessStaffPaymentEndpoint() throws Exception {
    mockMvc.perform(get("/api/v1/staff/payments/today")
            .header("Authorization", "Bearer " + tokenFor(customer)))
        .andExpect(status().isForbidden());
  }

  private JsonNode createBooking(String token, int startHour, int endHour) throws Exception {
    BookingRequest request = new BookingRequest(
        space.getId(),
        LocalDateTime.of(bookingDate, LocalTime.of(startHour, 0)),
        LocalDateTime.of(bookingDate, LocalTime.of(endHour, 0)),
        "Created by payment integration test"
    );

    MvcResult result = mockMvc.perform(post("/api/v1/bookings")
            .header("Authorization", "Bearer " + token)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request)))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.paymentStatus", equalTo("UNPAID")))
        .andReturn();

    return objectMapper.readTree(result.getResponse().getContentAsString());
  }

  private String getPaymentId(String bookingId, String token) throws Exception {
    MvcResult result = mockMvc.perform(get("/api/v1/bookings/{bookingId}/payment", bookingId)
            .header("Authorization", "Bearer " + token))
        .andExpect(status().isOk())
        .andReturn();
    return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
  }

  private String tokenFor(User user) {
    return jwtService.generateToken(user);
  }

  private User user(String fullName, Role role) {
    return new User(
        fullName,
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

  private void cleanDatabase() {
    paymentRepository.deleteAll();
    bookingRepository.deleteAll();
    blockedSlotRepository.deleteAll();
    availabilityRuleRepository.deleteAll();
    spaceRepository.deleteAll();
    userRepository.deleteAll();
  }
}
