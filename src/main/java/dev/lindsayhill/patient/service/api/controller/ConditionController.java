package dev.lindsayhill.patient.service.api.controller;

import dev.lindsayhill.patient.service.api.controller.dto.ConditionView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ConditionSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.ConditionUpdateRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.service.ConditionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@Slf4j
@RestController
public class ConditionController {

  private final ConditionService conditionService;

  @PostMapping("/conditions")
  public PagedResponse<ConditionView> getConditions(
      @RequestBody @Valid ConditionSearchRequest request) {
    log.debug("Received request to search conditions: {}", request);
    return conditionService.searchConditions(request);
  }

  @GetMapping("/conditions/pk/{conditionPk}")
  public ConditionView getConditionByPk(@PathVariable Long conditionPk) {
    log.debug("Received request to get condition by pk: {}", conditionPk);
    return conditionService.getConditionViewByConditionPk(conditionPk);
  }

  @PutMapping("/conditions/pk/{conditionPk}")
  public ConditionView updateCondition(
      @PathVariable Long conditionPk, @RequestBody @Valid ConditionUpdateRequest request) {
    log.debug(
        "Received request to update condition with pk: {} to clinical status: {}, verification status: {}",
        conditionPk,
        request.getClinicalStatus(),
        request.getVerificationStatus());
    return conditionService.updateCondition(conditionPk, request);
  }
}
