package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_ID;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_PK;
import static dev.lindsayhill.patient.service.api.FhirTestData.utc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto.FhirPatientName;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.PatientName;
import dev.lindsayhill.patient.service.api.model.enums.Gender;
import dev.lindsayhill.patient.service.api.repository.PatientRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

  @Mock private PatientRepository patientRepository;

  @InjectMocks private PatientService patientService;

  @Captor private ArgumentCaptor<Patient> patientCaptor;
  @Captor private ArgumentCaptor<String> patientIdCaptor;

  private static FhirPatientDto dto(FhirPatientName... names) {
    return FhirPatientDto.builder()
        .id(PATIENT_ID)
        .fhirPatientNames(List.of(names))
        .gender(Gender.FEMALE)
        .birthDate(utc(1985, 3, 12))
        .isActive(false)
        .build();
  }

  private static FhirPatientName fhirName(String use, String family, String... given) {
    return FhirPatientName.builder()
        .nameType(use)
        .familyName(family)
        .givenNames(List.of(given))
        .build();
  }

  private static PatientName name(
      Patient patient, String use, String family, String givenName, String firstName) {
    return PatientName.builder()
        .patient(patient)
        .nameType(use)
        .familyName(family)
        .givenName(givenName)
        .firstName(firstName)
        .build();
  }

  @Test
  void processPatient_new_savesPatientWithNonBlankNames() {
    FhirPatientName blankName = FhirPatientName.builder().build();

    patientService.processPatient(dto(fhirName("official", "Smith", "Jane", "Ann"), blankName));

    Patient expected =
        Patient.builder()
            .patientId(PATIENT_ID)
            .gender(Gender.FEMALE)
            .birthDate(utc(1985, 3, 12))
            .isActive(false)
            .build();
    expected.getPatientNames().add(name(expected, "official", "Smith", "Jane Ann", "Jane"));
    verify(patientRepository).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(patientRepository).save(patientCaptor.capture());
    assertThat(patientCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void processPatient_existing_mergesNewNamesAndUpdatesGenderAndActive() {
    Patient existing =
        Patient.builder()
            .pk(PATIENT_PK)
            .patientId(PATIENT_ID)
            .gender(Gender.UNKNOWN)
            .birthDate(utc(1985, 3, 12))
            .isActive(true)
            .build();
    existing.getPatientNames().add(name(existing, "OFFICIAL", "SMITH", "JANE", "JANE"));
    when(patientRepository.findByPatientId(PATIENT_ID)).thenReturn(existing);

    // The official name matches the existing one ignoring case, so only the nickname is added
    patientService.processPatient(
        dto(fhirName("official", "Smith", "Jane"), fhirName("nickname", null, "Janie")));

    Patient expected =
        Patient.builder()
            .pk(PATIENT_PK)
            .patientId(PATIENT_ID)
            .gender(Gender.FEMALE)
            .birthDate(utc(1985, 3, 12))
            .isActive(false)
            .build();
    expected.getPatientNames().add(name(expected, "OFFICIAL", "SMITH", "JANE", "JANE"));
    expected.getPatientNames().add(name(expected, "nickname", null, "Janie", "Janie"));
    verify(patientRepository).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(patientRepository).save(patientCaptor.capture());
    assertThat(patientCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
  }
}
