package dev.lindsayhill.patient.service.api.service;

import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirDocumentContentDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReference;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.DocumentReferenceMapper;
import dev.lindsayhill.patient.service.api.model.mapper.TerminologyCodeMapper;
import dev.lindsayhill.patient.service.api.repository.DocumentReferenceRepository;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

@Service
@RequiredArgsConstructor
@Slf4j
public class DocumentReferenceService {

  private final DocumentReferenceRepository documentReferenceRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;
  private final TerminologyCodeService terminologyCodeService;

  public DocumentReference findByPatientPkAndDocumentReferenceId(
      Long patientPk, String documentReferenceId) {
    return documentReferenceRepository.findByPatientPkAndDocumentReferenceId(
        patientPk, documentReferenceId);
  }

  /**
   * Resolves the subject patient, author, type codes and contents of a validated FHIR
   * DocumentReference, then saves it, or if one with the same patient and documentReferenceId
   * already exists, updates it, syncs its type codes and replaces its contents, all in one
   * transaction. Returns {@code null} if the document reference is skipped.
   *
   * <p>A content's Binary is not looked up here, because it may not be loaded yet. See {@code
   * DocumentReferenceContent.binaryId}.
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

    if (existing == null) {
      return documentReferenceRepository.save(incoming);
    }

    existing.setStatus(incoming.getStatus());
    existing.setRecordedText(incoming.getRecordedText());
    existing.setDocumentDate(incoming.getDocumentDate());
    existing.setAuthor(incoming.getAuthor());
    syncTypeCodes(existing, incoming);
    // Contents have no natural key, so replace them; orphanRemoval deletes the old rows
    existing.getContents().clear();
    incoming.getContents().forEach(existing::addContent);

    return documentReferenceRepository.save(existing);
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

  /** Maps the document reference and attaches its type codes and contents. */
  private DocumentReference buildDocumentReference(
      FhirDocumentReferenceDto dto, Patient patient, CareParty author) {
    DocumentReference documentReference =
        DocumentReferenceMapper.INSTANCE.toDocumentReference(
            dto, patient, recordedText(dto.getType()), author);

    if (dto.getType() != null) {
      resolveTypeCodes(dto.getType()).forEach(documentReference::addTypeCode);
    }
    for (FhirDocumentContentDto content : dto.getContent()) {
      documentReference.addContent(
          DocumentReferenceMapper.INSTANCE.toDocumentReferenceContent(content.getAttachment()));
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
