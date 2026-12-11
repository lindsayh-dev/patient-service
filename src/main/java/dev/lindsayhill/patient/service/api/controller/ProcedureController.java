package dev.lindsayhill.patient.service.api.controller;

import dev.lindsayhill.patient.service.api.controller.dto.ProcedureView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ProcedureSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.service.ProcedureService;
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
public class ProcedureController {

  private final ProcedureService procedureService;

  @PostMapping("/procedures")
  public PagedResponse<ProcedureView> getProcedures(
      @RequestBody @Valid ProcedureSearchRequest request) {
    log.debug("Received request to search procedures: {}", request);
    return procedureService.searchProcedures(request);
  }

  @GetMapping("/procedures/pk/{procedurePk}")
  public ProcedureView getProcedureByPk(@PathVariable Long procedurePk) {
    log.debug("Received request to get procedure by pk: {}", procedurePk);
    return procedureService.getProcedureViewByPk(procedurePk);
  }
}
