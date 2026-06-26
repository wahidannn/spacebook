package com.spacebook.coworking.payment;

import com.spacebook.coworking.booking.Booking;
import com.spacebook.coworking.common.exception.BadRequestException;
import com.spacebook.coworking.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payments")
public class Payment {

  @Id
  private UUID id;

  @Column(name = "invoice_number", nullable = false, unique = true)
  private String invoiceNumber;

  @OneToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "booking_id", nullable = false, unique = true)
  private Booking booking;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "customer_id", nullable = false)
  private User customer;

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal amount;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private PaymentStatus status;

  @Enumerated(EnumType.STRING)
  private PaymentMethod method;

  @Column(name = "paid_at")
  private LocalDateTime paidAt;

  @Column(name = "failed_at")
  private LocalDateTime failedAt;

  @Column(name = "expired_at")
  private LocalDateTime expiredAt;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  protected Payment() {
  }

  public Payment(String invoiceNumber, Booking booking, User customer, BigDecimal amount) {
    this.id = UUID.randomUUID();
    this.invoiceNumber = invoiceNumber;
    this.booking = booking;
    this.customer = customer;
    this.amount = amount;
    this.status = PaymentStatus.UNPAID;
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

  public void markPaid(LocalDateTime now) {
    if (status == PaymentStatus.PAID || status == PaymentStatus.EXPIRED || status == PaymentStatus.REFUNDED) {
      throw new BadRequestException("Payment cannot be marked as paid from current status");
    }

    this.status = PaymentStatus.PAID;
    this.method = PaymentMethod.SIMULATION;
    this.paidAt = now;
  }

  public void markFailed(LocalDateTime now) {
    if (status != PaymentStatus.UNPAID) {
      throw new BadRequestException("Only unpaid payments can be marked as failed");
    }

    this.status = PaymentStatus.FAILED;
    this.method = PaymentMethod.SIMULATION;
    this.failedAt = now;
  }

  public UUID getId() {
    return id;
  }

  public String getInvoiceNumber() {
    return invoiceNumber;
  }

  public Booking getBooking() {
    return booking;
  }

  public User getCustomer() {
    return customer;
  }

  public BigDecimal getAmount() {
    return amount;
  }

  public PaymentStatus getStatus() {
    return status;
  }

  public PaymentMethod getMethod() {
    return method;
  }

  public LocalDateTime getPaidAt() {
    return paidAt;
  }

  public LocalDateTime getFailedAt() {
    return failedAt;
  }

  public LocalDateTime getExpiredAt() {
    return expiredAt;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }
}
