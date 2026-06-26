package com.spacebook.coworking.availability;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvailabilityRuleRepository extends JpaRepository<AvailabilityRule, UUID> {

  List<AvailabilityRule> findAllBySpaceIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(UUID spaceId, Integer dayOfWeek);

  List<AvailabilityRule> findAllBySpaceIdOrderByDayOfWeekAscStartTimeAsc(UUID spaceId);
}
