package dev.lindsayhill.patient.service.api.controller;

import dev.lindsayhill.patient.service.api.controller.dto.MedicationRequestListView;
import dev.lindsayhill.patient.service.api.controller.dto.MedicationRequestView;
import dev.lindsayhill.patient.service.api.controller.dto.request.MedicationRequestSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.MedicationRequestUpdateRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.service.MedicationRequestService;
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
public class MedicationRequestController {

  private final MedicationRequestService medicationRequestService;

  @PostMapping("/medication-requests")
  public PagedResponse<MedicationRequestListView> getMedicationRequests(
      @RequestBody @Valid MedicationRequestSearchRequest request) {
    log.debug("Received request to search medication requests: {}", request);
    return medicationRequestService.searchMedicationRequests(request);
  }

  @GetMapping("/medication-requests/pk/{medicationRequestPk}")
  public MedicationRequestView getMedicationRequestByPk(@PathVariable Long medicationRequestPk) {
    log.debug("Received request to get medication request by pk: {}", medicationRequestPk);
    return medicationRequestService.getMedicationRequestViewByPk(medicationRequestPk);
  }

  @PutMapping("/medication-requests/pk/{medicationRequestPk}")
  public MedicationRequestView updateMedicationRequest(
      @PathVariable Long medicationRequestPk,
      @RequestBody @Valid MedicationRequestUpdateRequest request) {
    log.debug(
        "Received request to update medication request with pk: {} to status: {}",
        medicationRequestPk,
        request.getStatus());
    return medicationRequestService.updateMedicationRequest(medicationRequestPk, request);
  }
}
