package com.spacebook.coworking.booking;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.spacebook.coworking.availability.AvailabilityRuleRepository;
import com.spacebook.coworking.availability.BlockedSlotRepository;
import com.spacebook.coworking.payment.Payment;
import com.spacebook.coworking.payment.PaymentRepository;
import com.spacebook.coworking.space.Space;
import com.spacebook.coworking.space.SpaceRepository;
import com.spacebook.coworking.space.SpaceStatus;
import com.spacebook.coworking.space.SpaceType;
import com.spacebook.coworking.user.Role;
import com.spacebook.coworking.user.User;
import com.spacebook.coworking.user.UserRepository;
import com.spacebook.coworking.user.UserStatus;
import com.spacebook.coworking.security.JwtService;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StaffBookingManagementIntegrationTest {

  @Autowired
  private MockMvc mockMvc;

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
  private User staff;
  private User admin;
  private Space meetingRoom;
  private Space studioRoom;
  private LocalDate searchDate;
  private Booking unpaidBooking;
  private Booking paidBooking;
  private Booking failedPaymentBooking;

  @BeforeEach
  void setUp() {
    cleanDatabase();

    customer = userRepository.save(user("Jane Customer", Role.CUSTOMER));
    staff = userRepository.save(user("Sam Staff", Role.STAFF));
    admin = userRepository.save(user("Ada Admin", Role.ADMIN));
    meetingRoom = spaceRepository.save(space("Meeting Room A", SpaceType.MEETING_ROOM));
    studioRoom = spaceRepository.save(space("Studio Room A", SpaceType.STUDIO_ROOM));
    searchDate = LocalDate.now().plusDays(7);

    unpaidBooking = bookingRepository.save(booking(
        "BK-20990101-UNPAID",
        meetingRoom,
        LocalDateTime.of(searchDate, LocalTime.of(9, 0)),
        LocalDateTime.of(searchDate, LocalTime.of(10, 0))
    ));
    paymentRepository.save(new Payment("INV-20990101-UNPAID", unpaidBooking, customer, unpaidBooking.getTotalPrice()));

    paidBooking = bookingRepository.save(booking(
        "BK-20990101-PAID01",
        meetingRoom,
        LocalDateTime.of(searchDate, LocalTime.of(11, 0)),
        LocalDateTime.of(searchDate, LocalTime.of(12, 0))
    ));
    paidBooking.confirm();
    bookingRepository.save(paidBooking);
    Payment paidPayment = new Payment("INV-20990101-PAID01", paidBooking, customer, paidBooking.getTotalPrice());
    paidPayment.markPaid(LocalDateTime.now());
    paymentRepository.save(paidPayment);

    failedPaymentBooking = bookingRepository.save(booking(
        "BK-20990102-FAILED",
        studioRoom,
        LocalDateTime.of(searchDate.plusDays(1), LocalTime.of(9, 0)),
        LocalDateTime.of(searchDate.plusDays(1), LocalTime.of(10, 0))
    ));
    Payment failedPayment = new Payment(
        "INV-20990102-FAILED",
        failedPaymentBooking,
        customer,
        failedPaymentBooking.getTotalPrice()
    );
    failedPayment.markFailed(LocalDateTime.now());
    paymentRepository.save(failedPayment);
  }

  @AfterEach
  void tearDown() {
    cleanDatabase();
  }

  @Test
  void staffCanListBookingsWithPaginationShape() throws Exception {
    mockMvc.perform(get("/api/v1/staff/bookings")
            .header("Authorization", "Bearer " + tokenFor(staff))
            .queryParam("page", "0")
            .queryParam("size", "2"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(2)))
        .andExpect(jsonPath("$.totalElements", equalTo(3)))
        .andExpect(jsonPath("$.totalPages", equalTo(2)))
        .andExpect(jsonPath("$.page", equalTo(0)))
        .andExpect(jsonPath("$.size", equalTo(2)))
        .andExpect(jsonPath("$.first", equalTo(true)))
        .andExpect(jsonPath("$.last", equalTo(false)));
  }

  @Test
  void adminCanListBookings() throws Exception {
    mockMvc.perform(get("/api/v1/staff/bookings")
            .header("Authorization", "Bearer " + tokenFor(admin)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(3)));
  }

  @Test
  void customerCannotAccessStaffBookingList() throws Exception {
    mockMvc.perform(get("/api/v1/staff/bookings")
            .header("Authorization", "Bearer " + tokenFor(customer)))
        .andExpect(status().isForbidden());
  }

  @Test
  void staffCanFilterByDateStatusPaymentSpaceAndBookingCode() throws Exception {
    mockMvc.perform(get("/api/v1/staff/bookings")
            .header("Authorization", "Bearer " + tokenFor(staff))
            .queryParam("date", searchDate.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(2)));

    mockMvc.perform(get("/api/v1/staff/bookings")
            .header("Authorization", "Bearer " + tokenFor(staff))
            .queryParam("status", "CONFIRMED"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id", equalTo(paidBooking.getId().toString())));

    mockMvc.perform(get("/api/v1/staff/bookings")
            .header("Authorization", "Bearer " + tokenFor(staff))
            .queryParam("paymentStatus", "FAILED"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id", equalTo(failedPaymentBooking.getId().toString())));

    mockMvc.perform(get("/api/v1/staff/bookings")
            .header("Authorization", "Bearer " + tokenFor(staff))
            .queryParam("spaceId", studioRoom.getId().toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].spaceId", equalTo(studioRoom.getId().toString())));

    mockMvc.perform(get("/api/v1/staff/bookings")
            .header("Authorization", "Bearer " + tokenFor(staff))
            .queryParam("bookingCode", "bk-20990101-unpaid"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id", equalTo(unpaidBooking.getId().toString())));
  }

  @Test
  void staffCanViewBookingDetail() throws Exception {
    mockMvc.perform(get("/api/v1/staff/bookings/{id}", paidBooking.getId())
            .header("Authorization", "Bearer " + tokenFor(staff)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id", equalTo(paidBooking.getId().toString())))
        .andExpect(jsonPath("$.paymentStatus", equalTo("PAID")));
  }

  @Test
  void unknownStaffBookingDetailReturnsNotFound() throws Exception {
    mockMvc.perform(get("/api/v1/staff/bookings/{id}", UUID.randomUUID())
            .header("Authorization", "Bearer " + tokenFor(staff)))
        .andExpect(status().isNotFound());
  }

  @Test
  void invalidPageAndSizeReturnBadRequest() throws Exception {
    mockMvc.perform(get("/api/v1/staff/bookings")
            .header("Authorization", "Bearer " + tokenFor(staff))
            .queryParam("page", "-1"))
        .andExpect(status().isBadRequest());

    mockMvc.perform(get("/api/v1/staff/bookings")
            .header("Authorization", "Bearer " + tokenFor(staff))
            .queryParam("size", "101"))
        .andExpect(status().isBadRequest());
  }

  private Booking booking(String bookingCode, Space space, LocalDateTime startAt, LocalDateTime endAt) {
    return new Booking(bookingCode, customer, space, startAt, endAt, space.getPricePerHour(), null);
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

  private Space space(String name, SpaceType type) {
    return new Space(
        name,
        type,
        "Created by staff booking management integration test",
        8,
        new BigDecimal("150000.00"),
        "https://example.com/space.jpg",
        SpaceStatus.ACTIVE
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
