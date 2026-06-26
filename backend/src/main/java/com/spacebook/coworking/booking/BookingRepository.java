package com.spacebook.coworking.booking;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, UUID>, JpaSpecificationExecutor<Booking> {

  boolean existsByBookingCode(String bookingCode);

  List<Booking> findAllByCustomerIdOrderByCreatedAtDesc(UUID customerId);

  Optional<Booking> findByIdAndCustomerId(UUID id, UUID customerId);

  List<Booking> findAllByStartAtGreaterThanEqualAndStartAtLessThanOrderByStartAtAsc(
      LocalDateTime startInclusive,
      LocalDateTime endExclusive
  );

  @Query("""
      select count(booking) > 0 from Booking booking
      where booking.space.id = :spaceId
        and booking.status in :statuses
        and booking.startAt < :endAt
        and booking.endAt > :startAt
      """)
  boolean existsOverlappingActiveBooking(
      @Param("spaceId") UUID spaceId,
      @Param("startAt") LocalDateTime startAt,
      @Param("endAt") LocalDateTime endAt,
      @Param("statuses") Collection<BookingStatus> statuses
  );

  @Query("""
      select booking from Booking booking
      where booking.space.id = :spaceId
        and booking.status in :statuses
        and booking.startAt < :endAt
        and booking.endAt > :startAt
      order by booking.startAt asc
      """)
  List<Booking> findOverlappingActiveBookings(
      @Param("spaceId") UUID spaceId,
      @Param("startAt") LocalDateTime startAt,
      @Param("endAt") LocalDateTime endAt,
      @Param("statuses") Collection<BookingStatus> statuses
  );
}
