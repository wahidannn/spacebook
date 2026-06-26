package com.spacebook.coworking.booking;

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
import com.spacebook.coworking.booking.dto.BookingRequest;
import com.spacebook.coworking.payment.Payment;
import com.spacebook.coworking.payment.PaymentRepository;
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
class BookingControllerIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @Autowired
  private BookingRepository bookingRepository;

  @Autowired
  private PaymentRepository paymentRepository;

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
  private User admin;
  private Space space;
  private LocalDate bookingDate;
  private LocalDateTime startAt;
  private LocalDateTime endAt;

  @BeforeEach
  void setUp() {
    cleanDatabase();

    customer = userRepository.save(user("Jane Customer", Role.CUSTOMER));
    otherCustomer = userRepository.save(user("John Customer", Role.CUSTOMER));
    staff = userRepository.save(user("Sam Staff", Role.STAFF));
    admin = userRepository.save(user("Ada Admin", Role.ADMIN));
    space = spaceRepository.save(space("Meeting Room A", SpaceStatus.ACTIVE));
    bookingDate = LocalDate.now().plusDays(7);
    startAt = LocalDateTime.of(bookingDate, LocalTime.of(10, 0));
    endAt = LocalDateTime.of(bookingDate, LocalTime.of(12, 0));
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
  void customerCanCreateListAndViewOwnBooking() throws Exception {
    String customerToken = tokenFor(customer);

    MvcResult createResult = mockMvc.perform(post("/api/v1/bookings")
            .header("Authorization", "Bearer " + customerToken)
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request(startAt, endAt))))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id", notNullValue()))
        .andExpect(jsonPath("$.bookingCode", notNullValue()))
        .andExpect(jsonPath("$.status", equalTo("PENDING")))
        .andExpect(jsonPath("$.paymentStatus", equalTo("UNPAID")))
        .andExpect(jsonPath("$.totalPrice", equalTo(300000.00)))
        .andReturn();

    JsonNode json = objectMapper.readTree(createResult.getResponse().getContentAsString());
    String bookingId = json.get("id").asText();

    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id", equalTo(bookingId)))
        .andExpect(jsonPath("$.totalElements", equalTo(1)))
        .andExpect(jsonPath("$.page", equalTo(0)))
        .andExpect(jsonPath("$.size", equalTo(20)));

    mockMvc.perform(get("/api/v1/bookings/{id}", bookingId)
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id", equalTo(bookingId)));
  }

  @Test
  void customerCannotViewOrCancelAnotherCustomersBooking() throws Exception {
    Booking booking = bookingRepository.save(new Booking(
        "BK-20990101-ABC123",
        otherCustomer,
        space,
        startAt,
        endAt,
        new BigDecimal("300000.00"),
        null
    ));
    String customerToken = tokenFor(customer);

    mockMvc.perform(get("/api/v1/bookings/{id}", booking.getId())
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isNotFound());

    mockMvc.perform(post("/api/v1/bookings/{id}/cancel", booking.getId())
            .header("Authorization", "Bearer " + customerToken))
        .andExpect(status().isNotFound());
  }

  @Test
  void customerCanCancelOwnFutureBooking() throws Exception {
    Booking booking = bookingRepository.save(new Booking(
        "BK-20990101-ABC123",
        customer,
        space,
        startAt,
        endAt,
        new BigDecimal("300000.00"),
        null
    ));

    mockMvc.perform(post("/api/v1/bookings/{id}/cancel", booking.getId())
            .header("Authorization", "Bearer " + tokenFor(customer)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", equalTo("CANCELLED")))
        .andExpect(jsonPath("$.cancelledAt", notNullValue()));
  }

  @Test
  void staffCanListTodaysBookings() throws Exception {
    Booking todayBooking = bookingRepository.save(new Booking(
        "BK-20990101-TODAY1",
        customer,
        space,
        LocalDateTime.of(LocalDate.now(), LocalTime.of(10, 0)),
        LocalDateTime.of(LocalDate.now(), LocalTime.of(11, 0)),
        new BigDecimal("150000.00"),
        null
    ));

    mockMvc.perform(get("/api/v1/staff/bookings/today")
            .header("Authorization", "Bearer " + tokenFor(staff)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$", hasSize(1)))
        .andExpect(jsonPath("$[0].id", equalTo(todayBooking.getId().toString())));
  }

  @Test
  void staffAndAdminCanRunValidTransitions() throws Exception {
    Booking booking = bookingRepository.save(new Booking(
        "BK-20990101-ABC123",
        customer,
        space,
        startAt,
        endAt,
        new BigDecimal("300000.00"),
        null
    ));
    savePaidPayment(booking);

    mockMvc.perform(post("/api/v1/staff/bookings/{id}/confirm", booking.getId())
            .header("Authorization", "Bearer " + tokenFor(staff)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", equalTo("CONFIRMED")));

    mockMvc.perform(post("/api/v1/staff/bookings/{id}/complete", booking.getId())
            .header("Authorization", "Bearer " + tokenFor(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", equalTo("COMPLETED")));
  }

  @Test
  void noShowRequiresConfirmedBooking() throws Exception {
    Booking booking = bookingRepository.save(new Booking(
        "BK-20990101-ABC123",
        customer,
        space,
        startAt,
        endAt,
        new BigDecimal("300000.00"),
        null
    ));
    savePaidPayment(booking);

    mockMvc.perform(post("/api/v1/staff/bookings/{id}/no-show", booking.getId())
            .header("Authorization", "Bearer " + tokenFor(staff)))
        .andExpect(status().isBadRequest());

    mockMvc.perform(post("/api/v1/staff/bookings/{id}/confirm", booking.getId())
            .header("Authorization", "Bearer " + tokenFor(staff)))
        .andExpect(status().isOk());

    mockMvc.perform(post("/api/v1/staff/bookings/{id}/no-show", booking.getId())
            .header("Authorization", "Bearer " + tokenFor(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.status", equalTo("NO_SHOW")));
  }

  @Test
  void customerCannotAccessStaffEndpoints() throws Exception {
    mockMvc.perform(get("/api/v1/staff/bookings/today")
            .header("Authorization", "Bearer " + tokenFor(customer)))
        .andExpect(status().isForbidden());
  }

  @Test
  void invalidBookingRequestReturnsBadRequest() throws Exception {
    BookingRequest invalidRequest = request(startAt.plusMinutes(30), endAt);

    mockMvc.perform(post("/api/v1/bookings")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(invalidRequest)))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message", equalTo("Booking time must be aligned to exact hour")));
  }

  @Test
  void availabilityMarksBookedSlotsUnavailable() throws Exception {
    mockMvc.perform(post("/api/v1/bookings")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .contentType(MediaType.APPLICATION_JSON)
            .content(objectMapper.writeValueAsString(request(startAt, endAt))))
        .andExpect(status().isCreated());

    mockMvc.perform(get("/api/v1/spaces/{spaceId}/availability", space.getId())
            .queryParam("date", bookingDate.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.slots[0].available", equalTo(true)))
        .andExpect(jsonPath("$.slots[2].available", equalTo(false)))
        .andExpect(jsonPath("$.slots[3].available", equalTo(false)))
        .andExpect(jsonPath("$.slots[4].available", equalTo(true)));
  }

  private BookingRequest request(LocalDateTime start, LocalDateTime end) {
    return new BookingRequest(space.getId(), start, end, "Bring HDMI cable");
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

  private void savePaidPayment(Booking booking) {
    Payment payment = new Payment(
        "INV-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(),
        booking,
        booking.getCustomer(),
        booking.getTotalPrice()
    );
    payment.markPaid(LocalDateTime.now());
    paymentRepository.save(payment);
  }
}
