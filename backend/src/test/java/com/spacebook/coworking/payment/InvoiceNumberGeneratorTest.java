package com.spacebook.coworking.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spacebook.coworking.common.exception.BadRequestException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class InvoiceNumberGeneratorTest {

  private final PaymentRepository paymentRepository = org.mockito.Mockito.mock(PaymentRepository.class);
  private final InvoiceNumberGenerator generator = new InvoiceNumberGenerator(paymentRepository);

  @Test
  void generatesUniqueInvoiceNumber() {
    when(paymentRepository.existsByInvoiceNumber(org.mockito.ArgumentMatchers.anyString())).thenReturn(false);

    String invoiceNumber = generator.generate(LocalDate.of(2026, 6, 24));

    assertThat(invoiceNumber).startsWith("INV-20260624-");
    assertThat(invoiceNumber).hasSize(19);
  }

  @Test
  void retriesCollisionUpToThreeTimes() {
    when(paymentRepository.existsByInvoiceNumber(org.mockito.ArgumentMatchers.anyString())).thenReturn(true);

    assertThatThrownBy(() -> generator.generate(LocalDate.of(2026, 6, 24)))
        .isInstanceOf(BadRequestException.class)
        .hasMessage("Unable to generate unique invoice number");
    verify(paymentRepository, times(3)).existsByInvoiceNumber(org.mockito.ArgumentMatchers.anyString());
  }
}
