package dev.lindsayhill.patient.service.api.service;

import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirMedicationRequestDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.MedicationRequest;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.MedicationRequestMapper;
import dev.lindsayhill.patient.service.api.model.mapper.TerminologyCodeMapper;
import dev.lindsayhill.patient.service.api.repository.MedicationRequestRepository;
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

@Service
@RequiredArgsConstructor
@Slf4j
public class MedicationRequestService {

  private final MedicationRequestRepository medicationRequestRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;
  private final TerminologyCodeService terminologyCodeService;

  public MedicationRequest findByPatientPkAndMedicationRequestId(
      Long patientPk, String medicationRequestId) {
    return medicationRequestRepository.findByPatientPkAndMedicationRequestId(
        patientPk, medicationRequestId);
  }

  /**
   * Resolves the subject patient, requester and medication codes of a validated FHIR
   * MedicationRequest, then saves it, or if one with the same patient and medicationRequestId
   * already exists, updates it and syncs its codes, all in one transaction. Returns {@code null} if
   * the medication request is skipped.
   */
  @Transactional
  public MedicationRequest processMedicationRequest(FhirMedicationRequestDto dto) {
    Patient patient = resolvePatient(dto);
    if (patient == null) {
      return null;
    }
    CareParty requester = null;
    if (dto.getRequester() != null) {
      requester = resolveRequester(dto);
      if (requester == null) {
        return null;
      }
    }
    MedicationRequest incoming = buildMedicationRequest(dto, patient, requester);

    MedicationRequest existing =
        findByPatientPkAndMedicationRequestId(
            incoming.getPatient().getPk(), incoming.getMedicationRequestId());

    if (existing == null) {
      return medicationRequestRepository.save(incoming);
    }

    existing.setStatus(incoming.getStatus());
    existing.setIntent(incoming.getIntent());
    existing.setRecordedText(incoming.getRecordedText());
    existing.setAuthoredOn(incoming.getAuthoredOn());
    existing.setRequester(incoming.getRequester());
    existing.setDosageInstructions(incoming.getDosageInstructions());
    syncCodes(existing, incoming);

    return medicationRequestRepository.save(existing);
  }

  /** Finds the patient referenced by the medication request's subject, or {@code null}. */
  private Patient resolvePatient(FhirMedicationRequestDto dto) {
    CareParty subject;
    try {
      subject = CarePartyMapper.toCareParty(dto.getSubject());
    } catch (IllegalArgumentException ex) {
      log.warn(
          "Failed to map subject reference for medicationRequestId={}. Skipping.", dto.getId(), ex);
      return null;
    }

    Patient patient = patientService.findByPatientId(subject.getCarePartyValue());
    if (patient == null) {
      log.warn(
          "Patient not found for medication request, patientId={}, medicationRequestId={}."
              + " Skipping.",
          subject.getCarePartyValue(),
          dto.getId());
    }
    return patient;
  }

  /** Maps the requester and finds or creates it, or {@code null} if it can't be mapped. */
  private CareParty resolveRequester(FhirMedicationRequestDto dto) {
    CareParty requester;
    try {
      requester = CarePartyMapper.toCareParty(dto.getRequester());
    } catch (IllegalArgumentException ex) {
      log.warn(
          "Failed to map requester reference for medicationRequestId={}. Skipping.",
          dto.getId(),
          ex);
      return null;
    }
    // Outside the try: an exception through this transactional proxy marks the tx rollback-only
    return carePartyService.findOrCreate(requester);
  }

  /** Maps the medication request and attaches its medication codes. */
  private MedicationRequest buildMedicationRequest(
      FhirMedicationRequestDto dto, Patient patient, CareParty requester) {
    MedicationRequest medicationRequest =
        MedicationRequestMapper.INSTANCE.toMedicationRequest(
            dto, patient, recordedText(dto), requester);

    resolveCodes(
            TerminologyCodeMapper.INSTANCE.fromDisplayCodings(
                dto.getMedicationCodeableConcept().getCoding()))
        .forEach(medicationRequest::addCode);
    return medicationRequest;
  }

  /** The medication's {@code text}, or the first coding display if the text is blank. */
  private static String recordedText(FhirMedicationRequestDto dto) {
    FhirCodingExtendedOptionalTextDto medication = dto.getMedicationCodeableConcept();
    if (StringUtils.isNotBlank(medication.getText())) {
      return medication.getText();
    }
    return medication.getCoding().stream()
        .map(FhirCodingExtendedDto.FhirCodingDisplayDto::getDisplay)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  private Set<TerminologyCode> resolveCodes(Set<TerminologyCode> codes) {
    return codes.stream().map(terminologyCodeService::findOrCreate).collect(Collectors.toSet());
  }

  /**
   * Updates the existing medication request's codes in place, matching rows by terminology code pk,
   * so a code that stays is never deleted and re-inserted.
   */
  private void syncCodes(MedicationRequest existing, MedicationRequest incoming) {
    Map<Long, TerminologyCode> incomingByPk =
        incoming.getTerminologyCodes().stream()
            .collect(Collectors.toMap(TerminologyCode::getPk, Function.identity(), (a, b) -> a));

    existing
        .getCodes()
        .removeIf(code -> !incomingByPk.containsKey(code.getTerminologyCode().getPk()));

    Set<Long> existingPks =
        existing.getTerminologyCodes().stream()
            .map(TerminologyCode::getPk)
            .collect(Collectors.toSet());

    incomingByPk.forEach((pk, code) -> {
      if (!existingPks.contains(pk)) {
        existing.addCode(code);
      }
    });
  }
}
