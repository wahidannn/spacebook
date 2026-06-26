package com.spacebook.coworking.seed;

import com.spacebook.coworking.availability.AvailabilityRule;
import com.spacebook.coworking.availability.AvailabilityRuleRepository;
import com.spacebook.coworking.availability.BlockedSlot;
import com.spacebook.coworking.availability.BlockedSlotRepository;
import com.spacebook.coworking.booking.Booking;
import com.spacebook.coworking.booking.BookingRepository;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(2)
public class SampleDataSeeder implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(SampleDataSeeder.class);
  private static final String[] CUSTOMER_NAMES = {
      "Andi Pratama",
      "Sinta Maharani",
      "Budi Santoso",
      "Maya Lestari",
      "Rizky Ramadhan"
  };
  private static final String[] SPACE_NAMES = {
      "Ruang Rapat Sudirman",
      "Hot Desk Menteng",
      "Private Office Senayan",
      "Studio Kreatif Kemang",
      "Podcast Room Cikini"
  };
  private static final String[] SPACE_DESCRIPTIONS = {
      "Ruang meeting privat untuk diskusi tim dan presentasi klien.",
      "Area kerja fleksibel untuk freelancer dan remote worker.",
      "Kantor privat siap pakai untuk tim kecil.",
      "Studio multifungsi untuk konten, foto produk, dan workshop.",
      "Ruang podcast kedap suara dengan setup rekaman nyaman."
  };

  private final UserRepository userRepository;
  private final SpaceRepository spaceRepository;
  private final AvailabilityRuleRepository availabilityRuleRepository;
  private final BlockedSlotRepository blockedSlotRepository;
  private final BookingRepository bookingRepository;
  private final PaymentRepository paymentRepository;
  private final PasswordEncoder passwordEncoder;
  private final boolean enabled;
  private final String adminEmail;

  public SampleDataSeeder(
      UserRepository userRepository,
      SpaceRepository spaceRepository,
      AvailabilityRuleRepository availabilityRuleRepository,
      BlockedSlotRepository blockedSlotRepository,
      BookingRepository bookingRepository,
      PaymentRepository paymentRepository,
      PasswordEncoder passwordEncoder,
      @Value("${APP_SEED_SAMPLE_DATA_ENABLED:false}") boolean enabled,
      @Value("${APP_SEED_ADMIN_EMAIL:admin@example.com}") String adminEmail
  ) {
    this.userRepository = userRepository;
    this.spaceRepository = spaceRepository;
    this.availabilityRuleRepository = availabilityRuleRepository;
    this.blockedSlotRepository = blockedSlotRepository;
    this.bookingRepository = bookingRepository;
    this.paymentRepository = paymentRepository;
    this.passwordEncoder = passwordEncoder;
    this.enabled = enabled;
    this.adminEmail = adminEmail;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (!enabled) {
      return;
    }

    User admin = userRepository.findByEmail(adminEmail.toLowerCase())
        .orElseThrow(() -> new IllegalStateException("Sample data seed requires admin user " + adminEmail));
    LocalDate bookingDate = LocalDate.now().plusDays(1);
    Integer dayOfWeek = bookingDate.getDayOfWeek().getValue();

    for (int index = 1; index <= 5; index++) {
      Space space = seedSpace(index);
      seedAvailability(space, dayOfWeek);
      User customer = seedCustomer(index);
      Booking booking = seedBooking(index, customer, space, bookingDate);
      seedPayment(index, booking, customer);
      seedBlockedSlot(index, space, admin, bookingDate);
    }

    log.info("Sample data seed completed with 5 spaces, customers, bookings, payments, and blocked slots");
  }

  private Space seedSpace(int index) {
    String name = SPACE_NAMES[index - 1];
    return spaceRepository.findAll().stream()
        .filter(space -> space.getName().equals(name))
        .findFirst()
        .orElseGet(() -> spaceRepository.save(new Space(
            name,
            spaceType(index),
            SPACE_DESCRIPTIONS[index - 1],
            4 + index,
            new BigDecimal("100000.00").add(new BigDecimal(index * 25000)),
            "https://images.unsplash.com/photo-1497366754035-f200968a6e72",
            SpaceStatus.ACTIVE
        )));
  }

  private void seedAvailability(Space space, Integer dayOfWeek) {
    boolean exists = availabilityRuleRepository.findAllBySpaceIdOrderByDayOfWeekAscStartTimeAsc(space.getId()).stream()
        .anyMatch(rule -> rule.getDayOfWeek().equals(dayOfWeek)
            && rule.getStartTime().equals(LocalTime.of(8, 0))
            && rule.getEndTime().equals(LocalTime.of(18, 0)));
    if (!exists) {
      availabilityRuleRepository.save(new AvailabilityRule(
          space,
          dayOfWeek,
          LocalTime.of(8, 0),
          LocalTime.of(18, 0),
          true
      ));
    }
  }

  private User seedCustomer(int index) {
    String email = "customer%02d@example.com".formatted(index);
    return userRepository.findByEmail(email)
        .orElseGet(() -> userRepository.save(new User(
            CUSTOMER_NAMES[index - 1],
            email,
            passwordEncoder.encode("password123"),
            Role.CUSTOMER,
            UserStatus.ACTIVE
        )));
  }

  private Booking seedBooking(int index, User customer, Space space, LocalDate bookingDate) {
    String bookingCode = "BK-SEED-%02d".formatted(index);
    return bookingRepository.findAll().stream()
        .filter(booking -> booking.getBookingCode().equals(bookingCode))
        .findFirst()
        .orElseGet(() -> {
          LocalDateTime startAt = LocalDateTime.of(bookingDate, LocalTime.of(8 + index, 0));
          Booking booking = new Booking(
              bookingCode,
              customer,
              space,
              startAt,
              startAt.plusHours(1),
              space.getPricePerHour(),
              "Reservasi untuk kebutuhan kerja dan meeting"
          );
          if (index == 1 || index == 2 || index == 4) {
            booking.confirm();
          }
          if (index == 4) {
            booking.complete();
          }
          return bookingRepository.save(booking);
        });
  }

  private void seedPayment(int index, Booking booking, User customer) {
    String invoiceNumber = "INV-SEED-%02d".formatted(index);
    if (paymentRepository.existsByInvoiceNumber(invoiceNumber)) {
      return;
    }

    Payment payment = new Payment(invoiceNumber, booking, customer, booking.getTotalPrice());
    if (List.of(1, 2, 4).contains(index)) {
      payment.markPaid(LocalDateTime.now());
    }
    if (index == 5) {
      payment.markFailed(LocalDateTime.now());
    }
    paymentRepository.save(payment);
  }

  private void seedBlockedSlot(int index, Space space, User admin, LocalDate bookingDate) {
    String reason = "Maintenance ruang dan persiapan operasional";
    boolean exists = blockedSlotRepository
        .findAllBySpaceIdAndStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(
            space.getId(),
            bookingDate.plusDays(1).atStartOfDay(),
            bookingDate.atStartOfDay()
        )
        .stream()
        .anyMatch(blockedSlot -> reason.equals(blockedSlot.getReason()));
    if (!exists) {
      blockedSlotRepository.save(new BlockedSlot(
          space,
          LocalDateTime.of(bookingDate, LocalTime.of(13, 0)),
          LocalDateTime.of(bookingDate, LocalTime.of(14, 0)),
          reason,
          admin
      ));
    }
  }

  private SpaceType spaceType(int index) {
    return switch (index) {
      case 2 -> SpaceType.HOT_DESK;
      case 3 -> SpaceType.PRIVATE_OFFICE;
      case 4 -> SpaceType.STUDIO_ROOM;
      case 5 -> SpaceType.PODCAST_ROOM;
      default -> SpaceType.MEETING_ROOM;
    };
  }
}
