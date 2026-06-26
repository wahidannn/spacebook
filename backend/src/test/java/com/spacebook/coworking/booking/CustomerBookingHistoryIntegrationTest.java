package com.spacebook.coworking.booking;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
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
class CustomerBookingHistoryIntegrationTest {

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
  private User otherCustomer;
  private Space space;
  private LocalDate futureDate;
  private LocalDate pastDate;
  private Booking futureUnpaidBooking;
  private Booking futurePaidBooking;
  private Booking pastCompletedBooking;
  private Booking otherCustomerBooking;

  @BeforeEach
  void setUp() {
    cleanDatabase();

    customer = userRepository.save(user("Jane Customer"));
    otherCustomer = userRepository.save(user("John Customer"));
    space = spaceRepository.save(space());
    futureDate = LocalDate.now().plusDays(7);
    pastDate = LocalDate.now().minusDays(7);

    futureUnpaidBooking = bookingRepository.save(booking(
        "BK-20990101-FUTURE",
        customer,
        LocalDateTime.of(futureDate, LocalTime.of(9, 0)),
        LocalDateTime.of(futureDate, LocalTime.of(10, 0))
    ));
    paymentRepository.save(new Payment(
        "INV-20990101-FUTURE",
        futureUnpaidBooking,
        customer,
        futureUnpaidBooking.getTotalPrice()
    ));

    futurePaidBooking = bookingRepository.save(booking(
        "BK-20990101-PAID01",
        customer,
        LocalDateTime.of(futureDate.plusDays(1), LocalTime.of(9, 0)),
        LocalDateTime.of(futureDate.plusDays(1), LocalTime.of(10, 0))
    ));
    futurePaidBooking.confirm();
    bookingRepository.save(futurePaidBooking);
    Payment paidPayment = new Payment(
        "INV-20990101-PAID01",
        futurePaidBooking,
        customer,
        futurePaidBooking.getTotalPrice()
    );
    paidPayment.markPaid(LocalDateTime.now());
    paymentRepository.save(paidPayment);

    pastCompletedBooking = bookingRepository.save(booking(
        "BK-20990101-PAST01",
        customer,
        LocalDateTime.of(pastDate, LocalTime.of(9, 0)),
        LocalDateTime.of(pastDate, LocalTime.of(10, 0))
    ));
    pastCompletedBooking.confirm();
    pastCompletedBooking.complete();
    bookingRepository.save(pastCompletedBooking);
    Payment completedPayment = new Payment(
        "INV-20990101-PAST01",
        pastCompletedBooking,
        customer,
        pastCompletedBooking.getTotalPrice()
    );
    completedPayment.markPaid(LocalDateTime.now());
    paymentRepository.save(completedPayment);

    otherCustomerBooking = bookingRepository.save(booking(
        "BK-20990101-OTHER1",
        otherCustomer,
        LocalDateTime.of(futureDate, LocalTime.of(11, 0)),
        LocalDateTime.of(futureDate, LocalTime.of(12, 0))
    ));
    paymentRepository.save(new Payment(
        "INV-20990101-OTHER1",
        otherCustomerBooking,
        otherCustomer,
        otherCustomerBooking.getTotalPrice()
    ));
  }

  @AfterEach
  void tearDown() {
    cleanDatabase();
  }

  @Test
  void customerCanListOwnBookingsWithPaginationShape() throws Exception {
    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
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
  void customerDoesNotSeeOtherCustomersBookings() throws Exception {
    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(otherCustomer)))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id", equalTo(otherCustomerBooking.getId().toString())));
  }

  @Test
  void customerCanFilterUpcomingAndPast() throws Exception {
    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .queryParam("view", "UPCOMING"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(2)));

    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .queryParam("view", "PAST"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id", equalTo(pastCompletedBooking.getId().toString())));
  }

  @Test
  void customerCanFilterByStatusPaymentStatusAndDateRange() throws Exception {
    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .queryParam("status", "CONFIRMED"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id", equalTo(futurePaidBooking.getId().toString())));

    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .queryParam("paymentStatus", "UNPAID"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id", equalTo(futureUnpaidBooking.getId().toString())));

    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .queryParam("dateFrom", futureDate.toString())
            .queryParam("dateTo", futureDate.toString()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id", equalTo(futureUnpaidBooking.getId().toString())));
  }

  @Test
  void customerCanCombineFiltersWithAndLogic() throws Exception {
    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .queryParam("view", "UPCOMING")
            .queryParam("paymentStatus", "PAID"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.content", hasSize(1)))
        .andExpect(jsonPath("$.content[0].id", equalTo(futurePaidBooking.getId().toString())));
  }

  @Test
  void myBookingsRequiresAuthentication() throws Exception {
    mockMvc.perform(get("/api/v1/bookings/my"))
        .andExpect(status().isUnauthorized());
  }

  @Test
  void invalidFiltersReturnBadRequest() throws Exception {
    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .queryParam("view", "BROKEN"))
        .andExpect(status().isBadRequest());

    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .queryParam("page", "-1"))
        .andExpect(status().isBadRequest());

    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .queryParam("size", "101"))
        .andExpect(status().isBadRequest());

    mockMvc.perform(get("/api/v1/bookings/my")
            .header("Authorization", "Bearer " + tokenFor(customer))
            .queryParam("dateFrom", futureDate.toString())
            .queryParam("dateTo", pastDate.toString()))
        .andExpect(status().isBadRequest());
  }

  private Booking booking(String bookingCode, User customer, LocalDateTime startAt, LocalDateTime endAt) {
    return new Booking(bookingCode, customer, space, startAt, endAt, space.getPricePerHour(), null);
  }

  private String tokenFor(User user) {
    return jwtService.generateToken(user);
  }

  private User user(String fullName) {
    return new User(
        fullName,
        "customer-" + UUID.randomUUID() + "@example.com",
        passwordEncoder.encode("Password123"),
        Role.CUSTOMER,
        UserStatus.ACTIVE
    );
  }

  private Space space() {
    return new Space(
        "Meeting Room A",
        SpaceType.MEETING_ROOM,
        "Created by customer booking history integration test",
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
