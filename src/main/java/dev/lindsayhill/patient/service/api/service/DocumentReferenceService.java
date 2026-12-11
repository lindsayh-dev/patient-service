package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_FIRST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.ASC;

import com.blazebit.persistence.CriteriaBuilder;
import com.blazebit.persistence.CriteriaBuilderFactory;
import com.blazebit.persistence.PagedList;
import com.blazebit.persistence.WhereOrBuilder;
import com.blazebit.persistence.view.EntityViewManager;
import com.blazebit.persistence.view.EntityViewSetting;
import com.blazebit.persistence.view.Sorters;
import dev.lindsayhill.patient.service.api.controller.dto.DocumentReferenceListView;
import dev.lindsayhill.patient.service.api.controller.dto.DocumentReferenceView;
import dev.lindsayhill.patient.service.api.controller.dto.request.DocumentReferenceSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.DocumentReferenceSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirAttachmentDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirDocumentContentDto;
import dev.lindsayhill.patient.service.api.model.entity.BinaryResource;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReference;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReferenceCode;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.DocumentReferenceStatus;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.DocumentReferenceMapper;
import dev.lindsayhill.patient.service.api.model.mapper.TerminologyCodeMapper;
import dev.lindsayhill.patient.service.api.repository.blaze.DocumentReferenceViewRepository;
import dev.lindsayhill.patient.service.api.repository.jpa.DocumentReferenceRepository;
import dev.lindsayhill.patient.service.api.util.SearchUtils;
import jakarta.persistence.EntityManager;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentReferenceService {

  private final DocumentReferenceRepository documentReferenceRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;
  private final TerminologyCodeService terminologyCodeService;
  private final BinaryResourceService binaryResourceService;
  private final DocumentReferenceViewRepository documentReferenceViewRepository;
  private final EntityManager entityManager;
  private final EntityViewManager entityViewManager;
  private final CriteriaBuilderFactory builderFactory;

  public DocumentReference findByPatientPkAndDocumentReferenceId(
      Long patientPk, String documentReferenceId) {
    return documentReferenceRepository.findByPatientPkAndDocumentReferenceId(
        patientPk, documentReferenceId);
  }

  /** Returns the document reference's view, or throws 404 if it doesn't exist. */
  public DocumentReferenceView getDocumentReferenceViewByPk(Long documentReferencePk) {
    DocumentReferenceView view = documentReferenceViewRepository.findByPk(documentReferencePk);
    if (view == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Document reference not found");
    }
    return view;
  }

  public PagedResponse<DocumentReferenceListView> searchDocumentReferences(
      DocumentReferenceSearchRequest request) {
    CriteriaBuilder<DocumentReference> cb =
        builderFactory
            .create(entityManager, DocumentReference.class, "documentReference")
            .innerJoin("documentReference.patient", "patient")
            .where("patient.pk")
            .eq(request.getPatientPk());

    applyTextSearch(cb, request.getSearchText());
    applyStatusFilter(cb, request.getStatuses());
    applyDocumentDateFilter(cb, request.getDocumentDateFrom(), request.getDocumentDateTo());

    EntityViewSetting<DocumentReferenceListView, CriteriaBuilder<DocumentReferenceListView>>
        setting = EntityViewSetting.create(DocumentReferenceListView.class);
    applySort(setting, request.getSortOrders());

    PagedList<DocumentReferenceListView> results =
        entityViewManager
            .applySetting(setting, cb)
            .page(
                SearchUtils.getFirstResult(request.getPage(), request.getPageSize()),
                request.getPageSize())
            .getResultList();
    return PagedResponse.from(results, request.getPageSize());
  }

  /** Matches the recorded text or the alphabetically-first code display, ignoring case. */
  private void applyTextSearch(CriteriaBuilder<DocumentReference> cb, String searchText) {
    if (StringUtils.isBlank(searchText)) {
      return;
    }
    String likePattern = SearchUtils.getLikePattern(searchText.trim().toLowerCase());

    WhereOrBuilder<CriteriaBuilder<DocumentReference>> or =
        cb.whereOr()
            .where("LOWER(documentReference.recordedText)")
            .like()
            .value(likePattern)
            .escape(SearchUtils.LIKE_ESCAPE);

    // Same code as DocumentReferenceListView.codeDisplay
    or.whereSubquery()
        .from(DocumentReferenceCode.class, "searchCode")
        .select("MIN(LOWER(searchCode.terminologyCode.display))")
        .where("searchCode.documentReference")
        .eqExpression("documentReference")
        .end()
        .like()
        .value(likePattern)
        .escape(SearchUtils.LIKE_ESCAPE);

    or.endOr();
  }

  private void applyStatusFilter(
      CriteriaBuilder<DocumentReference> cb, List<DocumentReferenceStatus> statuses) {
    if (CollectionUtils.isEmpty(statuses)) {
      return;
    }
    cb.where("documentReference.status").in(statuses);
  }

  private void applyDocumentDateFilter(
      CriteriaBuilder<DocumentReference> cb,
      ZonedDateTime documentDateFrom,
      ZonedDateTime documentDateTo) {
    if (documentDateFrom != null) {
      cb.where("documentReference.documentDate").ge(documentDateFrom);
    }
    if (documentDateTo != null) {
      cb.where("documentReference.documentDate").le(documentDateTo);
    }
  }

  /**
   * Sorts on DocumentReferenceListView attributes, in request order, with pk last as the
   * tie-breaker. Defaults to the most recent document first.
   */
  private void applySort(
      EntityViewSetting<DocumentReferenceListView, ?> setting,
      List<SortOrder<DocumentReferenceSort>> sortOrders) {
    if (CollectionUtils.isEmpty(sortOrders)) {
      setting.addAttributeSorter("documentDate", Sorters.descending(false));
    } else {
      for (SortOrder<DocumentReferenceSort> sortOrder : sortOrders) {
        String attribute =
            switch (sortOrder.getField()) {
              case DOCUMENT_DATE -> "documentDate";
            };
        setting.addAttributeSorter(
            attribute,
            Sorters.sorter(
                sortOrder.getDirection() == ASC, sortOrder.getNullHandling() == NULLS_FIRST));
      }
    }
    setting.addAttributeSorter("pk", Sorters.ascending());
  }

  /**
   * Resolves the subject patient, author and type codes of a validated FHIR DocumentReference, then
   * saves it, or if one with the same patient and documentReferenceId already exists, updates it
   * and syncs its type codes, all in one transaction. Then it attaches the attachments: a {@code
   * Binary/<id>} url links that already-loaded Binary, and inline data is saved as a new Binary.
   * Returns {@code null} if the document reference is skipped.
   */
  @Transactional
  public DocumentReference processDocumentReference(FhirDocumentReferenceDto dto) {
    Patient patient = resolvePatient(dto);
    if (patient == null) {
      return null;
    }
    CareParty author = null;
    if (!CollectionUtils.isEmpty(dto.getAuthor())) {
      author = resolveAuthor(dto);
      if (author == null) {
        return null;
      }
    }
    DocumentReference incoming = buildDocumentReference(dto, patient, author);

    DocumentReference existing =
        findByPatientPkAndDocumentReferenceId(
            incoming.getPatient().getPk(), incoming.getDocumentReferenceId());

    DocumentReference saved;
    if (existing == null) {
      saved = documentReferenceRepository.save(incoming);
    } else {
      existing.setStatus(incoming.getStatus());
      existing.setRecordedText(incoming.getRecordedText());
      existing.setDocumentDate(incoming.getDocumentDate());
      existing.setAuthor(incoming.getAuthor());
      syncTypeCodes(existing, incoming);
      // Attachments have no natural key, so replace them
      binaryResourceService.detachAll(existing);
      saved = documentReferenceRepository.save(existing);
    }

    attachBinaries(saved, dto);
    return saved;
  }

  /**
   * Links or saves a Binary for each attachment of a saved document reference. Attachments whose
   * Binary can't be found or saved are skipped.
   */
  private void attachBinaries(DocumentReference documentReference, FhirDocumentReferenceDto dto) {
    for (FhirDocumentContentDto content : dto.getContent()) {
      FhirAttachmentDto attachment = content.getAttachment();
      String binaryId = DocumentReferenceMapper.toBinaryId(attachment.getUrl());
      BinaryResource binary =
          binaryId != null
              ? binaryResourceService.linkToDocumentReference(binaryId, documentReference)
              : binaryResourceService.saveInline(attachment, documentReference);
      if (binary != null) {
        documentReference.addBinary(binary);
      }
    }
  }

  /** Finds the patient referenced by the document reference's subject, or {@code null}. */
  private Patient resolvePatient(FhirDocumentReferenceDto dto) {
    CareParty subject;
    try {
      subject = CarePartyMapper.toCareParty(dto.getSubject());
    } catch (IllegalArgumentException ex) {
      log.warn(
          "Failed to map subject reference for documentReferenceId={}. Skipping.", dto.getId(), ex);
      return null;
    }

    Patient patient = patientService.findByPatientId(subject.getCarePartyValue());
    if (patient == null) {
      log.warn(
          "Patient not found for document reference, patientId={}, documentReferenceId={}."
              + " Skipping.",
          subject.getCarePartyValue(),
          dto.getId());
    }
    return patient;
  }

  /**
   * Maps the first author and finds or creates it, or {@code null} if it can't be mapped. The table
   * holds one care party, so any other authors are ignored.
   */
  private CareParty resolveAuthor(FhirDocumentReferenceDto dto) {
    if (dto.getAuthor().size() > 1) {
      log.info(
          "Document reference has {} authors, keeping the first, documentReferenceId={}",
          dto.getAuthor().size(),
          dto.getId());
    }
    CareParty author;
    try {
      author = CarePartyMapper.toCareParty(dto.getAuthor().getFirst());
    } catch (IllegalArgumentException ex) {
      log.warn(
          "Failed to map author reference for documentReferenceId={}. Skipping.", dto.getId(), ex);
      return null;
    }
    // Outside the try: an exception through this transactional proxy marks the tx rollback-only
    return carePartyService.findOrCreate(author);
  }

  /** Maps the document reference and attaches its type codes. */
  private DocumentReference buildDocumentReference(
      FhirDocumentReferenceDto dto, Patient patient, CareParty author) {
    DocumentReference documentReference =
        DocumentReferenceMapper.INSTANCE.toDocumentReference(
            dto, patient, recordedText(dto.getType()), author);

    if (dto.getType() != null) {
      resolveTypeCodes(dto.getType()).forEach(documentReference::addTypeCode);
    }
    return documentReference;
  }

  /**
   * The type's {@code text}, or the first coding display if the text is blank, or {@code null} if
   * there is no type.
   */
  private static String recordedText(FhirCodingExtendedOptionalTextDto type) {
    if (type == null) {
      return null;
    }
    if (StringUtils.isNotBlank(type.getText())) {
      return type.getText();
    }
    return type.getCoding().stream()
        .map(FhirCodingExtendedDto.FhirCodingDisplayDto::getDisplay)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  private Set<TerminologyCode> resolveTypeCodes(FhirCodingExtendedOptionalTextDto code) {
    return TerminologyCodeMapper.INSTANCE.fromDisplayCodings(code.getCoding()).stream()
        .map(terminologyCodeService::findOrCreate)
        .collect(Collectors.toSet());
  }

  /**
   * Updates the existing document reference's type codes in place, matching by terminology code pk,
   * so a code that stays is never deleted and re-inserted.
   */
  private void syncTypeCodes(DocumentReference existing, DocumentReference incoming) {
    Map<Long, TerminologyCode> incomingByPk =
        incoming.getTypeTerminologyCodes().stream()
            .collect(Collectors.toMap(TerminologyCode::getPk, Function.identity(), (a, b) -> a));

    existing
        .getTypeCodes()
        .removeIf(code -> !incomingByPk.containsKey(code.getTerminologyCode().getPk()));

    Set<Long> existingPks =
        existing.getTypeTerminologyCodes().stream()
            .map(TerminologyCode::getPk)
            .collect(Collectors.toSet());

    incomingByPk.forEach((pk, code) -> {
      if (!existingPks.contains(pk)) {
        existing.addTypeCode(code);
      }
    });
  }
}
