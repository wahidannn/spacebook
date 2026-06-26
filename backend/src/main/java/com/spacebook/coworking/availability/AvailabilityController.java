package com.spacebook.coworking.availability;

import com.spacebook.coworking.availability.dto.AvailabilityResponse;
import com.spacebook.coworking.availability.dto.AvailabilityRuleRequest;
import com.spacebook.coworking.availability.dto.AvailabilityRuleResponse;
import com.spacebook.coworking.availability.dto.BlockedSlotRequest;
import com.spacebook.coworking.availability.dto.BlockedSlotResponse;
import com.spacebook.coworking.security.AppUserPrincipal;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AvailabilityController {

  private final AvailabilityService availabilityService;

  public AvailabilityController(AvailabilityService availabilityService) {
    this.availabilityService = availabilityService;
  }

  @GetMapping("/api/v1/spaces/{spaceId}/availability")
  public AvailabilityResponse getAvailability(@PathVariable UUID spaceId, @RequestParam LocalDate date) {
    return availabilityService.getAvailability(spaceId, date);
  }

  @PostMapping("/api/v1/admin/spaces/{spaceId}/availability-rules")
  @ResponseStatus(HttpStatus.CREATED)
  public AvailabilityRuleResponse createAvailabilityRule(
      @PathVariable UUID spaceId,
      @Valid @RequestBody AvailabilityRuleRequest request
  ) {
    return availabilityService.createAvailabilityRule(spaceId, request);
  }

  @GetMapping("/api/v1/admin/spaces/{spaceId}/availability-rules")
  public List<AvailabilityRuleResponse> listAvailabilityRules(@PathVariable UUID spaceId) {
    return availabilityService.listAvailabilityRules(spaceId);
  }

  @GetMapping("/api/v1/staff/spaces/{spaceId}/availability-rules")
  public List<AvailabilityRuleResponse> listAvailabilityRulesForStaff(@PathVariable UUID spaceId) {
    return availabilityService.listAvailabilityRules(spaceId);
  }

  @PutMapping("/api/v1/admin/spaces/{spaceId}/availability-rules/{ruleId}")
  public AvailabilityRuleResponse updateAvailabilityRule(
      @PathVariable UUID spaceId,
      @PathVariable UUID ruleId,
      @Valid @RequestBody AvailabilityRuleRequest request
  ) {
    return availabilityService.updateAvailabilityRule(spaceId, ruleId, request);
  }

  @DeleteMapping("/api/v1/admin/spaces/{spaceId}/availability-rules/{ruleId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteAvailabilityRule(@PathVariable UUID spaceId, @PathVariable UUID ruleId) {
    availabilityService.deleteAvailabilityRule(spaceId, ruleId);
  }

  @PostMapping("/api/v1/staff/spaces/{spaceId}/blocked-slots")
  @ResponseStatus(HttpStatus.CREATED)
  public BlockedSlotResponse createBlockedSlot(
      @PathVariable UUID spaceId,
      @Valid @RequestBody BlockedSlotRequest request,
      @AuthenticationPrincipal AppUserPrincipal principal
  ) {
    return availabilityService.createBlockedSlot(spaceId, request, principal.getId());
  }

  @GetMapping("/api/v1/staff/spaces/{spaceId}/blocked-slots")
  public List<BlockedSlotResponse> listBlockedSlots(@PathVariable UUID spaceId, @RequestParam LocalDate date) {
    return availabilityService.listBlockedSlots(spaceId, date);
  }

  @DeleteMapping("/api/v1/staff/spaces/{spaceId}/blocked-slots/{blockedSlotId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void deleteBlockedSlot(@PathVariable UUID spaceId, @PathVariable UUID blockedSlotId) {
    availabilityService.deleteBlockedSlot(spaceId, blockedSlotId);
  }
}
