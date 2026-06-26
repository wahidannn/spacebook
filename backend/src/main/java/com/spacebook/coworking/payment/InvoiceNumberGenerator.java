package com.spacebook.coworking.payment;

import com.spacebook.coworking.common.exception.BadRequestException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class InvoiceNumberGenerator {

  private static final String CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
  private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.BASIC_ISO_DATE;
  private static final int RANDOM_LENGTH = 6;
  private static final int MAX_ATTEMPTS = 3;

  private final SecureRandom random = new SecureRandom();
  private final PaymentRepository paymentRepository;

  public InvoiceNumberGenerator(PaymentRepository paymentRepository) {
    this.paymentRepository = paymentRepository;
  }

  public String generate(LocalDate date) {
    for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
      String invoiceNumber = "INV-" + DATE_FORMATTER.format(date) + "-" + randomSuffix();
      if (!paymentRepository.existsByInvoiceNumber(invoiceNumber)) {
        return invoiceNumber;
      }
    }

    throw new BadRequestException("Unable to generate unique invoice number");
  }

  private String randomSuffix() {
    StringBuilder builder = new StringBuilder(RANDOM_LENGTH);
    for (int index = 0; index < RANDOM_LENGTH; index++) {
      builder.append(CHARS.charAt(random.nextInt(CHARS.length())));
    }
    return builder.toString();
  }
}
