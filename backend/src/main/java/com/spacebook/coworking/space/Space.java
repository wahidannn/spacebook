package com.spacebook.coworking.space;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "spaces")
public class Space {

  @Id
  private UUID id;

  @Column(nullable = false)
  private String name;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private SpaceType type;

  @Column(columnDefinition = "TEXT")
  private String description;

  @Column(nullable = false)
  private Integer capacity;

  @Column(name = "price_per_hour", nullable = false, precision = 12, scale = 2)
  private BigDecimal pricePerHour;

  @Column(name = "image_url", columnDefinition = "TEXT")
  private String imageUrl;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private SpaceStatus status;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  protected Space() {
  }

  public Space(
      String name,
      SpaceType type,
      String description,
      Integer capacity,
      BigDecimal pricePerHour,
      String imageUrl,
      SpaceStatus status
  ) {
    this.id = UUID.randomUUID();
    apply(name, type, description, capacity, pricePerHour, imageUrl, status);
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

  public void apply(
      String name,
      SpaceType type,
      String description,
      Integer capacity,
      BigDecimal pricePerHour,
      String imageUrl,
      SpaceStatus status
  ) {
    this.name = name;
    this.type = type;
    this.description = description;
    this.capacity = capacity;
    this.pricePerHour = pricePerHour;
    this.imageUrl = imageUrl;
    this.status = status;
  }

  public void deactivate() {
    this.status = SpaceStatus.INACTIVE;
  }

  public UUID getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public SpaceType getType() {
    return type;
  }

  public String getDescription() {
    return description;
  }

  public Integer getCapacity() {
    return capacity;
  }

  public BigDecimal getPricePerHour() {
    return pricePerHour;
  }

  public String getImageUrl() {
    return imageUrl;
  }

  public SpaceStatus getStatus() {
    return status;
  }

  public LocalDateTime getCreatedAt() {
    return createdAt;
  }

  public LocalDateTime getUpdatedAt() {
    return updatedAt;
  }
}
