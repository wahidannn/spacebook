package com.spacebook.coworking.booking;

import com.spacebook.coworking.booking.dto.BookingRequest;
import com.spacebook.coworking.booking.dto.BookingResponse;
import com.spacebook.coworking.booking.dto.CustomerBookingSearchRequest;
import com.spacebook.coworking.booking.dto.StaffBookingSearchRequest;
import com.spacebook.coworking.common.response.PageResponse;
import com.spacebook.coworking.payment.PaymentStatus;
import com.spacebook.coworking.security.AppUserPrincipal;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class BookingController {

  private final BookingService bookingService;

  public BookingController(BookingService bookingService) {
    this.bookingService = bookingService;
  }

  @PostMapping("/api/v1/bookings")
  @ResponseStatus(HttpStatus.CREATED)
  public BookingResponse createBooking(
      @Valid @RequestBody BookingRequest request,
      @AuthenticationPrincipal AppUserPrincipal principal
  ) {
    return bookingService.createBooking(request, principal.getId());
  }

  @GetMapping("/api/v1/bookings/my")
  public PageResponse<BookingResponse> getMyBookings(
      @AuthenticationPrincipal AppUserPrincipal principal,
      @RequestParam(defaultValue = "ALL") CustomerBookingView view,
      @RequestParam(required = false) BookingStatus status,
      @RequestParam(required = false) PaymentStatus paymentStatus,
      @RequestParam(required = false) LocalDate dateFrom,
      @RequestParam(required = false) LocalDate dateTo,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size
  ) {
    return PageResponse.from(bookingService.searchMyBookings(new CustomerBookingSearchRequest(
        principal.getId(),
        view,
        status,
        paymentStatus,
        dateFrom,
        dateTo,
        page,
        size
    )));
  }

  @GetMapping("/api/v1/bookings/{id}")
  public BookingResponse getMyBooking(
      @PathVariable UUID id,
      @AuthenticationPrincipal AppUserPrincipal principal
  ) {
    return bookingService.getMyBooking(id, principal.getId());
  }

  @PostMapping("/api/v1/bookings/{id}/cancel")
  public BookingResponse cancelMyBooking(
      @PathVariable UUID id,
      @AuthenticationPrincipal AppUserPrincipal principal
  ) {
    return bookingService.cancelMyBooking(id, principal.getId());
  }

  @GetMapping("/api/v1/staff/bookings/today")
  public List<BookingResponse> getTodayBookings() {
    return bookingService.getTodayBookings();
  }

  @GetMapping("/api/v1/staff/bookings")
  public PageResponse<BookingResponse> searchStaffBookings(
      @RequestParam(required = false) LocalDate date,
      @RequestParam(required = false) BookingStatus status,
      @RequestParam(required = false) PaymentStatus paymentStatus,
      @RequestParam(required = false) UUID spaceId,
      @RequestParam(required = false) String bookingCode,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size
  ) {
    return PageResponse.from(bookingService.searchStaffBookings(new StaffBookingSearchRequest(
        date,
        status,
        paymentStatus,
        spaceId,
        bookingCode,
        page,
        size
    )));
  }

  @GetMapping("/api/v1/staff/bookings/{id}")
  public BookingResponse getStaffBooking(@PathVariable UUID id) {
    return bookingService.getStaffBooking(id);
  }

  @PostMapping("/api/v1/staff/bookings/{id}/confirm")
  public BookingResponse confirmBooking(@PathVariable UUID id) {
    return bookingService.confirmBooking(id);
  }

  @PostMapping("/api/v1/staff/bookings/{id}/complete")
  public BookingResponse completeBooking(@PathVariable UUID id) {
    return bookingService.completeBooking(id);
  }

  @PostMapping("/api/v1/staff/bookings/{id}/no-show")
  public BookingResponse markNoShow(@PathVariable UUID id) {
    return bookingService.markNoShow(id);
  }
}
