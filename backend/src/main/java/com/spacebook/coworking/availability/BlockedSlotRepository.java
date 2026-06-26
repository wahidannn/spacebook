package com.spacebook.coworking.availability;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BlockedSlotRepository extends JpaRepository<BlockedSlot, UUID> {

  List<BlockedSlot> findAllBySpaceIdAndStartAtLessThanAndEndAtGreaterThan(
      UUID spaceId,
      LocalDateTime dateEnd,
      LocalDateTime dateStart
  );

  List<BlockedSlot> findAllBySpaceIdAndStartAtLessThanAndEndAtGreaterThanOrderByStartAtAsc(
      UUID spaceId,
      LocalDateTime dateEnd,
      LocalDateTime dateStart
  );
}
