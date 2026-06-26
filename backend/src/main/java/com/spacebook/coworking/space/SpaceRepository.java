package com.spacebook.coworking.space;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpaceRepository extends JpaRepository<Space, UUID> {

  List<Space> findAllByStatusOrderByNameAsc(SpaceStatus status);

  Optional<Space> findByIdAndStatus(UUID id, SpaceStatus status);
}
