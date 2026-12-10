package dev.lindsayhill.patient.service.api.service;

import dev.lindsayhill.patient.service.api.model.dto.FhirClinicalNoteDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.ClinicalNote;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.ClinicalNoteMapper;
import dev.lindsayhill.patient.service.api.repository.ClinicalNoteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ClinicalNoteService {

  private final ClinicalNoteRepository clinicalNoteRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;

  public ClinicalNote findByPatientPkAndClinicalNoteId(Long patientPk, String clinicalNoteId) {
    return clinicalNoteRepository.findByPatientPkAndClinicalNoteId(patientPk, clinicalNoteId);
  }

  /**
   * Resolves the subject patient and author of a validated ClinicalNote, then saves it, or if one
   * with the same patient and clinicalNoteId already exists, updates it, all in one transaction.
   * Returns {@code null} if the clinical note is skipped.
   */
  @Transactional
  public ClinicalNote processClinicalNote(FhirClinicalNoteDto dto) {
    Patient patient = resolvePatient(dto);
    if (patient == null) {
      return null;
    }
    CareParty author = null;
    if (dto.getAuthor() != null) {
      author = resolveAuthor(dto);
      if (author == null) {
        return null;
      }
    }
    ClinicalNote incoming = ClinicalNoteMapper.INSTANCE.toClinicalNote(dto, patient, author);

    ClinicalNote existing =
        findByPatientPkAndClinicalNoteId(
            incoming.getPatient().getPk(), incoming.getClinicalNoteId());

    if (existing == null) {
      return clinicalNoteRepository.save(incoming);
    }

    existing.setStatus(incoming.getStatus());
    existing.setNoteDate(incoming.getNoteDate());
    existing.setContent(incoming.getContent());
    existing.setAuthor(incoming.getAuthor());

    return clinicalNoteRepository.save(existing);
  }

  /** Finds the patient referenced by the clinical note's subject, or {@code null}. */
  private Patient resolvePatient(FhirClinicalNoteDto dto) {
    CareParty subject;
    try {
      subject = CarePartyMapper.toCareParty(dto.getSubject());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map subject reference for clinicalNoteId={}. Skipping.", dto.getId(), ex);
      return null;
    }

    Patient patient = patientService.findByPatientId(subject.getCarePartyValue());
    if (patient == null) {
      log.warn(
          "Patient not found for clinical note, patientId={}, clinicalNoteId={}. Skipping.",
          subject.getCarePartyValue(),
          dto.getId());
    }
    return patient;
  }

  /** Maps the author and finds or creates it, or {@code null} if it can't be mapped. */
  private CareParty resolveAuthor(FhirClinicalNoteDto dto) {
    CareParty author;
    try {
      author = CarePartyMapper.toCareParty(dto.getAuthor());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map author reference for clinicalNoteId={}. Skipping.", dto.getId(), ex);
      return null;
    }
    // Outside the try: an exception through this transactional proxy marks the tx rollback-only
    return carePartyService.findOrCreate(author);
  }
}
