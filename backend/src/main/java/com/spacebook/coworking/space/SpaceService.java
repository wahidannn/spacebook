package com.spacebook.coworking.space;

import com.spacebook.coworking.common.exception.ResourceNotFoundException;
import com.spacebook.coworking.space.dto.SpaceRequest;
import com.spacebook.coworking.space.dto.SpaceResponse;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SpaceService {

  private final SpaceRepository spaceRepository;

  public SpaceService(SpaceRepository spaceRepository) {
    this.spaceRepository = spaceRepository;
  }

  @Transactional(readOnly = true)
  public List<SpaceResponse> listActiveSpaces() {
    return spaceRepository.findAllByStatusOrderByNameAsc(SpaceStatus.ACTIVE)
        .stream()
        .map(SpaceResponse::from)
        .toList();
  }

  @Transactional(readOnly = true)
  public SpaceResponse getActiveSpace(UUID id) {
    Space space = spaceRepository.findByIdAndStatus(id, SpaceStatus.ACTIVE)
        .orElseThrow(() -> new ResourceNotFoundException("Space not found"));

    return SpaceResponse.from(space);
  }

  @Transactional
  public SpaceResponse createSpace(SpaceRequest request) {
    Space space = new Space(
        trim(request.name()),
        request.type(),
        trimToNull(request.description()),
        request.capacity(),
        request.pricePerHour(),
        trimToNull(request.imageUrl()),
        request.status()
    );

    return SpaceResponse.from(spaceRepository.save(space));
  }

  @Transactional
  public SpaceResponse updateSpace(UUID id, SpaceRequest request) {
    Space space = findSpace(id);
    space.apply(
        trim(request.name()),
        request.type(),
        trimToNull(request.description()),
        request.capacity(),
        request.pricePerHour(),
        trimToNull(request.imageUrl()),
        request.status()
    );

    return SpaceResponse.from(space);
  }

  @Transactional
  public void deleteSpace(UUID id) {
    Space space = findSpace(id);
    space.deactivate();
  }

  private Space findSpace(UUID id) {
    return spaceRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Space not found"));
  }

  private String trim(String value) {
    return value.trim();
  }

  private String trimToNull(String value) {
    if (value == null || value.isBlank()) {
      return null;
    }

    return value.trim();
  }
}
