package dev.lindsayhill.patient.service.api.service;

import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Condition;
import dev.lindsayhill.patient.service.api.model.entity.ConditionCode;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.ConditionCodeType;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.ConditionMapper;
import dev.lindsayhill.patient.service.api.model.mapper.TerminologyCodeMapper;
import dev.lindsayhill.patient.service.api.repository.ConditionRepository;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConditionService {

  private final ConditionRepository conditionRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;
  private final TerminologyCodeService terminologyCodeService;

  public Condition findByPatientPkAndConditionId(Long patientPk, String conditionId) {
    return conditionRepository.findByPatientPkAndConditionId(patientPk, conditionId);
  }

  /**
   * Resolves the subject patient, recorder and terminology codes of a validated FHIR Condition,
   * then saves it, or if one with the same patient and conditionId already exists, updates its
   * abatement date and syncs its codes, all in one transaction. Returns {@code null} if the
   * condition is skipped.
   */
  @Transactional
  public Condition processCondition(FhirConditionDto dto) {
    Patient patient = resolvePatient(dto);
    if (patient == null) {
      return null;
    }
    CareParty recorder = resolveRecorder(dto);
    if (recorder == null) {
      return null;
    }
    Condition incoming = buildCondition(dto, patient, recorder);

    Condition existing =
        findByPatientPkAndConditionId(incoming.getPatient().getPk(), incoming.getConditionId());

    if (existing == null) {
      return conditionRepository.save(incoming);
    }

    existing.setAbatementDateTime(incoming.getAbatementDateTime());
    syncCodes(existing, incoming);

    return conditionRepository.save(existing);
  }

  /** Finds the patient referenced by the condition's subject, or {@code null} if not found. */
  private Patient resolvePatient(FhirConditionDto dto) {
    CareParty subject;
    try {
      subject = CarePartyMapper.toCareParty(dto.getSubject());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map subject reference for conditionId={}. Skipping.", dto.getId(), ex);
      return null;
    }

    Patient patient = patientService.findByPatientId(subject.getCarePartyValue());
    if (patient == null) {
      log.warn(
          "Patient not found for condition, patientId={}, conditionId={}. Skipping.",
          subject.getCarePartyValue(),
          dto.getId());
    }
    return patient;
  }

  /**
   * Maps the condition's recorder and finds or creates it, or {@code null} if it can't be mapped.
   */
  private CareParty resolveRecorder(FhirConditionDto dto) {
    CareParty recorder;
    try {
      recorder = CarePartyMapper.toCareParty(dto.getRecorder());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map recorder reference for conditionId={}. Skipping.", dto.getId(), ex);
      return null;
    }
    // Outside the try: an exception through this transactional proxy marks the tx rollback-only
    return carePartyService.findOrCreate(recorder);
  }

  /** Maps the condition and attaches its condition, clinical status and verification codes. */
  private Condition buildCondition(FhirConditionDto dto, Patient patient, CareParty recorder) {
    Condition condition =
        ConditionMapper.INSTANCE.toCondition(dto, patient, dto.getCode().getText(), recorder);

    addCodes(
        condition,
        TerminologyCodeMapper.INSTANCE.fromExtendedCode(dto.getCode()),
        ConditionCodeType.CONDITION_CODE);
    addCodes(
        condition,
        TerminologyCodeMapper.INSTANCE.fromClinicalStatusCodings(
            dto.getClinicalStatus().getCoding()),
        ConditionCodeType.CLINICAL_STATUS);
    addCodes(
        condition,
        TerminologyCodeMapper.INSTANCE.fromVerificationStatusCodings(
            dto.getVerificationStatus().getCoding()),
        ConditionCodeType.VERIFICATION_STATUS);
    return condition;
  }

  /** Finds or creates each code and adds it to the condition with the given type. */
  private void addCodes(Condition condition, Set<TerminologyCode> codes, ConditionCodeType type) {
    resolveCodes(codes).forEach(code -> condition.addCode(code, type));
  }

  private Set<TerminologyCode> resolveCodes(Set<TerminologyCode> codes) {
    return codes.stream().map(terminologyCodeService::findOrCreate).collect(Collectors.toSet());
  }

  /**
   * Updates the existing condition's codes in place, matching rows by terminology code pk, so a
   * code that stays is never deleted and re-inserted under the same composite PK.
   */
  private void syncCodes(Condition existing, Condition incoming) {
    Map<Long, ConditionCode> incomingByTerminologyPk =
        incoming.getCodes().stream()
            .collect(
                Collectors.toMap(
                    code -> code.getTerminologyCode().getPk(),
                    Function.identity(),
                    (first, second) -> first));

    existing
        .getCodes()
        .removeIf(code -> !incomingByTerminologyPk.containsKey(code.getTerminologyCode().getPk()));

    Map<Long, ConditionCode> existingByTerminologyPk =
        existing.getCodes().stream()
            .collect(
                Collectors.toMap(code -> code.getTerminologyCode().getPk(), Function.identity()));

    incomingByTerminologyPk.forEach((terminologyPk, incomingCode) -> {
      ConditionCode existingCode = existingByTerminologyPk.get(terminologyPk);
      if (existingCode != null) {
        existingCode.setConditionCodeType(incomingCode.getConditionCodeType());
      } else {
        existing.addCode(incomingCode.getTerminologyCode(), incomingCode.getConditionCodeType());
      }
    });
  }
}
