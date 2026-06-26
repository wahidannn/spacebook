package com.spacebook.coworking.booking;

import com.spacebook.coworking.common.exception.BadRequestException;
import com.spacebook.coworking.space.Space;
import com.spacebook.coworking.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bookings")
public class Booking {

  @Id
  private UUID id;

  @Column(name = "booking_code", nullable = false, unique = true)
  private String bookingCode;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "customer_id", nullable = false)
  private User customer;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "space_id", nullable = false)
  private Space space;

  @Column(name = "start_at", nullable = false)
  private LocalDateTime startAt;

  @Column(name = "end_at", nullable = false)
  private LocalDateTime endAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private BookingStatus status;

  @Column(name = "total_price", nullable = false, precision = 12, scale = 2)
  private BigDecimal totalPrice;

  @Column(columnDefinition = "TEXT")
  private String notes;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  @Column(name = "cancelled_at")
  private LocalDateTime cancelledAt;

  protected Booking() {
  }

  public Booking(
      String bookingCode,
      User customer,
      Space space,
      LocalDateTime startAt,
      LocalDateTime endAt,
      BigDecimal totalPrice,
      String notes
  ) {
    this.id = UUID.randomUUID();
    this.bookingCode = bookingCode;
    this.customer = customer;
    this.space = space;
    this.startAt = startAt;
    this.endAt = endAt;
    this.status = BookingStatus.PENDING;
    this.totalPrice = totalPrice;
    this.notes = notes;
  }

  @PrePersist
  void onCreate() {
    LocalDateTime now = LocalDateTime.now();
    this.createdAt = now;
    this.updatedAt = now;
  }

  @PreUpdate
  void onUpdate() {
    this.updatedAt = LocalDateTime.now();
  }

  public void cancel(LocalDateTime now) {
    if (status != BookingStatus.PENDING && status != BookingStatus.CONFIRMED) {
      throw new BadRequestException("Only pending or confirmed bookings can be cancelled");
    }
    if (!startAt.isAfter(now)) {
      throw new BadRequestException("Booking cannot be cancelled after start time");
    }

    this.status = BookingStatus.CANCELLED;
    this.cancelledAt = now;
  }

  public void confirm() {
    if (status != BookingStatus.PENDING) {
      throw new BadRequestException("Only pending bookings can be confirmed");
    }

    this.status = BookingStatus.CONFIRMED;
  }

  public void complete() {
    if (status != BookingStatus.CONFIRMED) {
      throw new BadRequestException("Only confirmed bookings can be completed");
    }

    this.status = BookingStatus.COMPLETED;
  }

  public void markNoShow() {
    if (status != BookingStatus.CONFIRMED) {
      throw new BadRequestException("Only confirmed bookings can be marked as no-show");
    }

    this.status = BookingStatus.NO_SHOW;
  }

  public UUID getId() {
    return id;
  }

  public String getBookingCode() {
    return bookingCode;
  }

  public User getCustomer() {
    return customer;
  }

  public Space getSpace() {
    return space;
  }

  public LocalDateTime getStartAt() {
    return startAt;
  }

  public LocalDateTime getEndAt() {
    return endAt;
  }

  public BookingStatus getStatus() {
    return status;
  }

  public BigDecimal getTotalPrice() {
    return totalPrice;
  }

  public String getNotes() {
    return notes;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }

  public LocalDateTime getCancelledAt() {
    return cancelledAt;
  }
}
