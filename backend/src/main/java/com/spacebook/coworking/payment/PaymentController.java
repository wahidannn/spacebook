package com.spacebook.coworking.payment;

import com.spacebook.coworking.payment.dto.PaymentResponse;
import com.spacebook.coworking.security.AppUserPrincipal;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentController {

  private final PaymentService paymentService;

  public PaymentController(PaymentService paymentService) {
    this.paymentService = paymentService;
  }

  @GetMapping("/api/v1/payments/my")
  public List<PaymentResponse> getMyPayments(@AuthenticationPrincipal AppUserPrincipal principal) {
    return paymentService.getMyPayments(principal.getId());
  }

  @GetMapping("/api/v1/bookings/{bookingId}/payment")
  public PaymentResponse getMyBookingPayment(
      @PathVariable UUID bookingId,
      @AuthenticationPrincipal AppUserPrincipal principal
  ) {
    return paymentService.getMyBookingPayment(bookingId, principal.getId());
  }

  @PostMapping("/api/v1/payments/{paymentId}/simulate-success")
  public PaymentResponse simulateSuccess(
      @PathVariable UUID paymentId,
      @AuthenticationPrincipal AppUserPrincipal principal
  ) {
    return paymentService.simulateSuccess(paymentId, principal.getId());
  }

  @PostMapping("/api/v1/payments/{paymentId}/simulate-failed")
  public PaymentResponse simulateFailed(
      @PathVariable UUID paymentId,
      @AuthenticationPrincipal AppUserPrincipal principal
  ) {
    return paymentService.simulateFailed(paymentId, principal.getId());
  }

  @GetMapping("/api/v1/staff/payments/today")
  public List<PaymentResponse> getTodayPayments() {
    return paymentService.getTodayPayments();
  }
}
