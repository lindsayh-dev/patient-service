package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_ID;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_PK;
import static dev.lindsayhill.patient.service.api.FhirTestData.careParty;
import static dev.lindsayhill.patient.service.api.FhirTestData.patient;
import static dev.lindsayhill.patient.service.api.FhirTestData.reference;
import static dev.lindsayhill.patient.service.api.FhirTestData.subject;
import static dev.lindsayhill.patient.service.api.FhirTestData.utc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.lindsayhill.patient.service.api.model.dto.FhirClinicalNoteDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.ClinicalNote;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalNoteStatus;
import dev.lindsayhill.patient.service.api.repository.ClinicalNoteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ClinicalNoteServiceTest {

  @Mock private ClinicalNoteRepository clinicalNoteRepository;
  @Mock private PatientService patientService;
  @Mock private CarePartyService carePartyService;

  @InjectMocks private ClinicalNoteService clinicalNoteService;

  @Captor private ArgumentCaptor<String> patientIdCaptor;

  @Captor private ArgumentCaptor<Long> patientPkCaptor;

  @Captor private ArgumentCaptor<String> idCaptor;

  @Captor private ArgumentCaptor<ClinicalNote> clinicalNoteCaptor;
  @Captor private ArgumentCaptor<CareParty> carePartyCaptor;

  private final Patient patient = patient();
  private final CareParty author = careParty("Practitioner", "dr-1", "Dr One");

  private static FhirClinicalNoteDto dto(String authorReference) {
    return FhirClinicalNoteDto.builder()
        .id("n1")
        .status(ClinicalNoteStatus.FINAL)
        .subject(subject())
        .author(authorReference == null ? null : reference(authorReference, "Dr One"))
        .date(utc(2024, 5, 1))
        .content("Patient is doing well.")
        .build();
  }

  private ClinicalNote.ClinicalNoteBuilder<?, ?> expectedBuilder() {
    return ClinicalNote.builder()
        .patient(patient)
        .clinicalNoteId("n1")
        .status(ClinicalNoteStatus.FINAL)
        .noteDate(utc(2024, 5, 1))
        .content("Patient is doing well.");
  }

  @Test
  void processClinicalNote_new_savesWithAuthor() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(author);

    clinicalNoteService.processClinicalNote(dto("Practitioner/dr-1"));

    verify(patientService).findByPatientId(patientIdCaptor.capture());

    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);

    verify(clinicalNoteRepository)
        .findByPatientPkAndClinicalNoteId(patientPkCaptor.capture(), idCaptor.capture());

    assertThat(patientPkCaptor.getValue()).isEqualTo(PATIENT_PK);

    assertThat(idCaptor.getValue()).isEqualTo("n1");
    verify(clinicalNoteRepository).save(clinicalNoteCaptor.capture());
    assertThat(clinicalNoteCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(expectedBuilder().author(author).build());

    verify(carePartyService).findOrCreate(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue()).usingRecursiveComparison().isEqualTo(author);
  }

  @Test
  void processClinicalNote_newWithoutAuthor_savesWithoutAuthor() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    clinicalNoteService.processClinicalNote(dto(null));

    verify(clinicalNoteRepository).save(clinicalNoteCaptor.capture());
    assertThat(clinicalNoteCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(expectedBuilder().build());
    verifyNoInteractions(carePartyService);
  }

  @Test
  void processClinicalNote_existing_updatesFields() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(author);
    ClinicalNote existing =
        ClinicalNote.builder()
            .pk(9L)
            .patient(patient)
            .clinicalNoteId("n1")
            .status(ClinicalNoteStatus.PRELIMINARY)
            .noteDate(utc(2024, 4, 1))
            .content("Draft")
            .build();
    when(clinicalNoteRepository.findByPatientPkAndClinicalNoteId(PATIENT_PK, "n1"))
        .thenReturn(existing);

    clinicalNoteService.processClinicalNote(dto("Practitioner/dr-1"));

    verify(clinicalNoteRepository).save(clinicalNoteCaptor.capture());
    assertThat(clinicalNoteCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(expectedBuilder().pk(9L).author(author).build());
  }

  @Test
  void processClinicalNote_patientNotFound_skips() {
    clinicalNoteService.processClinicalNote(dto("Practitioner/dr-1"));

    verify(patientService).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(clinicalNoteRepository, never()).save(any());
    verifyNoInteractions(carePartyService);
  }

  @Test
  void processClinicalNote_invalidAuthorReference_skips() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    clinicalNoteService.processClinicalNote(dto("dr-1"));

    verifyNoInteractions(carePartyService, clinicalNoteRepository);
  }
}
