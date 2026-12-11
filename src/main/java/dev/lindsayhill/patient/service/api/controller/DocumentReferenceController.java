package dev.lindsayhill.patient.service.api.controller;

import dev.lindsayhill.patient.service.api.controller.dto.DocumentReferenceListView;
import dev.lindsayhill.patient.service.api.controller.dto.DocumentReferenceView;
import dev.lindsayhill.patient.service.api.controller.dto.request.DocumentReferenceSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.service.DocumentReferenceService;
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
public class DocumentReferenceController {

  private final DocumentReferenceService documentReferenceService;

  @PostMapping("/document-references")
  public PagedResponse<DocumentReferenceListView> getDocumentReferences(
      @RequestBody @Valid DocumentReferenceSearchRequest request) {
    log.debug("Received request to search document references: {}", request);
    return documentReferenceService.searchDocumentReferences(request);
  }

  @GetMapping("/document-references/pk/{documentReferencePk}")
  public DocumentReferenceView getDocumentReferenceByPk(@PathVariable Long documentReferencePk) {
    log.debug("Received request to get document reference by pk: {}", documentReferencePk);
    return documentReferenceService.getDocumentReferenceViewByPk(documentReferencePk);
  }
}
