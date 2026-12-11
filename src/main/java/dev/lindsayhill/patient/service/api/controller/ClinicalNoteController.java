package dev.lindsayhill.patient.service.api.controller;

import dev.lindsayhill.patient.service.api.controller.dto.ClinicalNoteListView;
import dev.lindsayhill.patient.service.api.controller.dto.ClinicalNoteView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ClinicalNoteSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.service.ClinicalNoteService;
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
public class ClinicalNoteController {

  private final ClinicalNoteService clinicalNoteService;

  @PostMapping("/clinical-notes")
  public PagedResponse<ClinicalNoteListView> getClinicalNotes(
      @RequestBody @Valid ClinicalNoteSearchRequest request) {
    log.debug("Received request to search clinical notes: {}", request);
    return clinicalNoteService.searchClinicalNotes(request);
  }

  @GetMapping("/clinical-notes/pk/{clinicalNotePk}")
  public ClinicalNoteView getClinicalNoteByPk(@PathVariable Long clinicalNotePk) {
    log.debug("Received request to get clinical note by pk: {}", clinicalNotePk);
    return clinicalNoteService.getClinicalNoteViewByPk(clinicalNotePk);
  }
}
