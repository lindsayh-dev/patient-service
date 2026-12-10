package dev.lindsayhill.patient.service.api.service;

import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirProcedureDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.Procedure;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.ProcedureMapper;
import dev.lindsayhill.patient.service.api.model.mapper.TerminologyCodeMapper;
import dev.lindsayhill.patient.service.api.repository.ProcedureRepository;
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
public class ProcedureService {

  private final ProcedureRepository procedureRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;
  private final TerminologyCodeService terminologyCodeService;

  public Procedure findByPatientPkAndProcedureId(Long patientPk, String procedureId) {
    return procedureRepository.findByPatientPkAndProcedureId(patientPk, procedureId);
  }

  /**
   * Resolves the subject patient, performer and codes of a validated FHIR Procedure, then saves it,
   * or if one with the same patient and procedureId already exists, updates it and syncs its codes,
   * all in one transaction. Returns {@code null} if the procedure is skipped.
   */
  @Transactional
  public Procedure processProcedure(FhirProcedureDto dto) {
    Patient patient = resolvePatient(dto);
    if (patient == null) {
      return null;
    }
    CareParty performer = null;
    if (!CollectionUtils.isEmpty(dto.getPerformer())) {
      performer = resolvePerformer(dto);
      if (performer == null) {
        return null;
      }
    }
    Procedure incoming = buildProcedure(dto, patient, performer);

    Procedure existing =
        findByPatientPkAndProcedureId(incoming.getPatient().getPk(), incoming.getProcedureId());

    if (existing == null) {
      return procedureRepository.save(incoming);
    }

    existing.setStatus(incoming.getStatus());
    existing.setRecordedText(incoming.getRecordedText());
    existing.setPerformedDateTime(incoming.getPerformedDateTime());
    existing.setPerformedPeriodStart(incoming.getPerformedPeriodStart());
    existing.setPerformedPeriodEnd(incoming.getPerformedPeriodEnd());
    existing.setPerformer(incoming.getPerformer());
    syncCodes(existing, incoming);

    return procedureRepository.save(existing);
  }

  /** Finds the patient referenced by the procedure's subject, or {@code null}. */
  private Patient resolvePatient(FhirProcedureDto dto) {
    CareParty subject;
    try {
      subject = CarePartyMapper.toCareParty(dto.getSubject());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map subject reference for procedureId={}. Skipping.", dto.getId(), ex);
      return null;
    }

    Patient patient = patientService.findByPatientId(subject.getCarePartyValue());
    if (patient == null) {
      log.warn(
          "Patient not found for procedure, patientId={}, procedureId={}. Skipping.",
          subject.getCarePartyValue(),
          dto.getId());
    }
    return patient;
  }

  /**
   * Maps the first performer's actor and finds or creates it, or {@code null} if it can't be
   * mapped. The table holds one care party, so any other performers are ignored.
   */
  private CareParty resolvePerformer(FhirProcedureDto dto) {
    if (dto.getPerformer().size() > 1) {
      log.info(
          "Procedure has {} performers, keeping the first, procedureId={}",
          dto.getPerformer().size(),
          dto.getId());
    }
    CareParty performer;
    try {
      performer = CarePartyMapper.toCareParty(dto.getPerformer().getFirst().getActor());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map performer reference for procedureId={}. Skipping.", dto.getId(), ex);
      return null;
    }
    // Outside the try: an exception through this transactional proxy marks the tx rollback-only
    return carePartyService.findOrCreate(performer);
  }

  /** Maps the procedure and attaches its codes. */
  private Procedure buildProcedure(FhirProcedureDto dto, Patient patient, CareParty performer) {
    Procedure procedure =
        ProcedureMapper.INSTANCE.toProcedure(dto, patient, recordedText(dto.getCode()), performer);

    resolveCodes(dto.getCode()).forEach(procedure::addCode);
    return procedure;
  }

  /** The code's {@code text}, or the first coding display if the text is blank. */
  private static String recordedText(FhirCodingExtendedOptionalTextDto code) {
    if (StringUtils.isNotBlank(code.getText())) {
      return code.getText();
    }
    return code.getCoding().stream()
        .map(FhirCodingExtendedDto.FhirCodingDisplayDto::getDisplay)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  private Set<TerminologyCode> resolveCodes(FhirCodingExtendedOptionalTextDto code) {
    return TerminologyCodeMapper.INSTANCE.fromDisplayCodings(code.getCoding()).stream()
        .map(terminologyCodeService::findOrCreate)
        .collect(Collectors.toSet());
  }

  /**
   * Updates the existing procedure's codes in place, matching by terminology code pk, so a code
   * that stays is never deleted and re-inserted.
   */
  private void syncCodes(Procedure existing, Procedure incoming) {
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
