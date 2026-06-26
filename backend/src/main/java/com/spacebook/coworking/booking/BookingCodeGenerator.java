package com.spacebook.coworking.booking;

import com.spacebook.coworking.common.exception.BadRequestException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class BookingCodeGenerator {

  private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
  private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;
  private static final int RANDOM_LENGTH = 6;
  private static final int MAX_ATTEMPTS = 3;

  private final SecureRandom random = new SecureRandom();
  private final BookingRepository bookingRepository;

  public BookingCodeGenerator(BookingRepository bookingRepository) {
    this.bookingRepository = bookingRepository;
  }

  public String generate(LocalDate date) {
    for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
      String code = "BK-" + DATE_FORMATTER.format(date) + "-" + randomSuffix();
      if (!bookingRepository.existsByBookingCode(code)) {
        return code;
      }
    }

    throw new BadRequestException("Unable to generate unique booking code");
  }

  private String randomSuffix() {
    StringBuilder builder = new StringBuilder(RANDOM_LENGTH);
    for (int index = 0; index < RANDOM_LENGTH; index++) {
      builder.append(CHARS.charAt(random.nextInt(CHARS.length())));
    }
    return builder.toString();
  }
}
