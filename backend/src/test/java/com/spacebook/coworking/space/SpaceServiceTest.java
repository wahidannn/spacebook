package com.spacebook.coworking.space;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.spacebook.coworking.common.exception.ResourceNotFoundException;
import com.spacebook.coworking.space.dto.SpaceRequest;
import com.spacebook.coworking.space.dto.SpaceResponse;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SpaceServiceTest {

  @Mock
  private SpaceRepository spaceRepository;

  private SpaceService spaceService;

  @BeforeEach
  void setUp() {
    spaceService = new SpaceService(spaceRepository);
  }

  @Test
  void createSpaceSucceeds() {
    SpaceRequest request = validRequest(" Meeting Room A ");
    when(spaceRepository.save(any(Space.class))).thenAnswer(invocation -> invocation.getArgument(0));

    SpaceResponse response = spaceService.createSpace(request);

    ArgumentCaptor<Space> spaceCaptor = ArgumentCaptor.forClass(Space.class);
    verify(spaceRepository).save(spaceCaptor.capture());
    Space savedSpace = spaceCaptor.getValue();

    assertThat(savedSpace.getName()).isEqualTo("Meeting Room A");
    assertThat(savedSpace.getType()).isEqualTo(SpaceType.MEETING_ROOM);
    assertThat(savedSpace.getCapacity()).isEqualTo(8);
    assertThat(savedSpace.getPricePerHour()).isEqualByComparingTo("150000.00");
    assertThat(savedSpace.getStatus()).isEqualTo(SpaceStatus.ACTIVE);
    assertThat(response.name()).isEqualTo("Meeting Room A");
  }

  @Test
  void updateSpaceSucceeds() {
    UUID id = UUID.randomUUID();
    Space space = existingSpace("Meeting Room A", SpaceStatus.ACTIVE);
    SpaceRequest request = new SpaceRequest(
        "Studio Room",
        SpaceType.STUDIO_ROOM,
        "Recording studio",
        4,
        new BigDecimal("200000.00"),
        "https://example.com/studio.jpg",
        SpaceStatus.ACTIVE
    );
    when(spaceRepository.findById(id)).thenReturn(Optional.of(space));

    SpaceResponse response = spaceService.updateSpace(id, request);

    assertThat(response.name()).isEqualTo("Studio Room");
    assertThat(response.type()).isEqualTo(SpaceType.STUDIO_ROOM);
    assertThat(response.capacity()).isEqualTo(4);
    assertThat(response.pricePerHour()).isEqualByComparingTo("200000.00");
  }

  @Test
  void deleteSpaceSoftDeletesToInactive() {
    UUID id = UUID.randomUUID();
    Space space = existingSpace("Meeting Room A", SpaceStatus.ACTIVE);
    when(spaceRepository.findById(id)).thenReturn(Optional.of(space));

    spaceService.deleteSpace(id);

    assertThat(space.getStatus()).isEqualTo(SpaceStatus.INACTIVE);
  }

  @Test
  void getActiveSpaceFailsForInactiveSpace() {
    UUID id = UUID.randomUUID();
    when(spaceRepository.findByIdAndStatus(id, SpaceStatus.ACTIVE)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> spaceService.getActiveSpace(id))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("Space not found");
  }

  @Test
  void updateSpaceFailsWhenIdDoesNotExist() {
    UUID id = UUID.randomUUID();
    when(spaceRepository.findById(id)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> spaceService.updateSpace(id, validRequest("Meeting Room A")))
        .isInstanceOf(ResourceNotFoundException.class)
        .hasMessage("Space not found");
  }

  private SpaceRequest validRequest(String name) {
    return new SpaceRequest(
        name,
        SpaceType.MEETING_ROOM,
        "Room for small team meetings",
        8,
        new BigDecimal("150000.00"),
        "https://example.com/room-a.jpg",
        SpaceStatus.ACTIVE
    );
  }

  private Space existingSpace(String name, SpaceStatus status) {
    return new Space(
        name,
        SpaceType.MEETING_ROOM,
        "Room for small team meetings",
        8,
        new BigDecimal("150000.00"),
        "https://example.com/room-a.jpg",
        status
    );
  }
}
