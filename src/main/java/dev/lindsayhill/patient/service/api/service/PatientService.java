package dev.lindsayhill.patient.service.api.service;

import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.PatientName;
import dev.lindsayhill.patient.service.api.model.mapper.PatientMapper;
import dev.lindsayhill.patient.service.api.repository.PatientRepository;
import io.micrometer.common.util.StringUtils;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Strings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

@Service
@RequiredArgsConstructor
public class PatientService {

  private final PatientRepository patientRepository;

  public Patient findByPatientId(String patientId) {
    return patientRepository.findByPatientId(patientId);
  }

  /**
   * Maps a validated FHIR Patient DTO to a {@link Patient} and saves it, or if one with the same
   * patientId already exists, merges its names (skipping duplicates by nameType, givenName and
   * familyName) and updates gender and isActive. Runs in a transaction so the existing patient's
   * lazy names can be loaded.
   */
  @Transactional
  public Patient processPatient(FhirPatientDto fhirPatientDto) {
    Patient incoming = PatientMapper.INSTANCE.toPatient(fhirPatientDto);
    Patient existing = findByPatientId(incoming.getPatientId());
    if (!CollectionUtils.isEmpty(incoming.getPatientNames())) {
      incoming.setPatientNames(
          incoming.getPatientNames().stream()
              .filter(name ->
                  StringUtils.isNotBlank(name.getNameType())
                      || StringUtils.isNotBlank(name.getGivenName())
                      || StringUtils.isNotBlank(name.getFamilyName()))
              .toList());
    }

    if (existing == null) {
      if (incoming.getPatientNames() != null) {
        incoming.getPatientNames().forEach(name -> name.setPatient(incoming));
      }
      return patientRepository.save(incoming);
    }

    mergePatientNames(existing, incoming.getPatientNames());
    existing.setGender(incoming.getGender());
    existing.setIsActive(incoming.getIsActive());
    return patientRepository.save(existing);
  }

  private static void mergePatientNames(Patient existing, List<PatientName> incomingNames) {
    if (CollectionUtils.isEmpty(incomingNames)) {
      return;
    }

    for (PatientName name : incomingNames) {
      boolean duplicate =
          existing.getPatientNames().stream()
              .anyMatch(existingName ->
                  Strings.CI.equals(existingName.getNameType(), name.getNameType())
                      && Strings.CI.equals(existingName.getGivenName(), name.getGivenName())
                      && Strings.CI.equals(existingName.getFamilyName(), name.getFamilyName()));
      if (!duplicate) {
        name.setPatient(existing);
        existing.getPatientNames().add(name);
      }
    }
  }
}
