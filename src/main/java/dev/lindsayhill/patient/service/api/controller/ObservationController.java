package dev.lindsayhill.patient.service.api.controller;

import dev.lindsayhill.patient.service.api.controller.dto.ObservationView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ObservationSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.service.ObservationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@Slf4j
@RestController
public class ObservationController {

  private final ObservationService observationService;

  @PostMapping("/observations")
  public PagedResponse<ObservationView> getObservations(
      @RequestBody @Valid ObservationSearchRequest request) {
    log.debug("Received request to search observations: {}", request);
    return observationService.searchObservations(request);
  }

  @GetMapping("/observations/pk/{observationPk}")
  public ObservationView getObservationByPk(@PathVariable Long observationPk) {
    log.debug("Received request to get observation by pk: {}", observationPk);
    return observationService.getObservationViewByPk(observationPk);
  }
}
