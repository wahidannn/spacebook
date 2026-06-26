package com.spacebook.coworking.space;

import com.spacebook.coworking.space.dto.SpaceRequest;
import com.spacebook.coworking.space.dto.SpaceResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SpaceController {

  private final SpaceService spaceService;

  public SpaceController(SpaceService spaceService) {
    this.spaceService = spaceService;
  }

  @GetMapping("/api/v1/spaces")
  public List<SpaceResponse> listSpaces() {
    return spaceService.listActiveSpaces();
  }

  @GetMapping("/api/v1/spaces/{id}")
  public SpaceResponse getSpace(@PathVariable UUID id) {
    return spaceService.getActiveSpace(id);
  }

  @PostMapping("/api/v1/admin/spaces")
  @ResponseStatus(HttpStatus.CREATED)
  public SpaceResponse createSpace(@Valid @RequestBody SpaceRequest request) {
    return spaceService.createSpace(request);
  }

  @PutMapping("/api/v1/admin/spaces/{id}")
  public SpaceResponse updateSpace(@PathVariable UUID id, @Valid @RequestBody SpaceRequest request) {
    return spaceService.updateSpace(id, request);
  }

  @DeleteMapping("/api/v1/admin/spaces/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteSpace(@PathVariable UUID id) {
    spaceService.deleteSpace(id);
  }
}
