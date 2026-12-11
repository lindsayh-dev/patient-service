package dev.lindsayhill.patient.service.api.controller;

import dev.lindsayhill.patient.service.api.controller.dto.PatientView;
import dev.lindsayhill.patient.service.api.controller.dto.request.PatientSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.service.PatientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@Slf4j
public class PatientController {

  private final PatientService patientService;

  @PostMapping("/patients")
  public PagedResponse<PatientView> getPatients(@RequestBody @Valid PatientSearchRequest request) {
    log.debug("Received request to search patients: {}", request);
    return patientService.searchPatients(request);
  }

  @GetMapping("/patients/pk/{patientPk}")
  public PatientView getPatientByPk(@PathVariable Long patientPk) {
    log.debug("Received request to get patient by pk: {}", patientPk);
    return patientService.getPatientViewByPatientPk(patientPk);
  }
}
