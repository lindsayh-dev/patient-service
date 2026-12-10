package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_ID;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_PK;
import static dev.lindsayhill.patient.service.api.FhirTestData.SNOMED;
import static dev.lindsayhill.patient.service.api.FhirTestData.careParty;
import static dev.lindsayhill.patient.service.api.FhirTestData.code;
import static dev.lindsayhill.patient.service.api.FhirTestData.coding;
import static dev.lindsayhill.patient.service.api.FhirTestData.concept;
import static dev.lindsayhill.patient.service.api.FhirTestData.findOrCreateFrom;
import static dev.lindsayhill.patient.service.api.FhirTestData.patient;
import static dev.lindsayhill.patient.service.api.FhirTestData.reference;
import static dev.lindsayhill.patient.service.api.FhirTestData.savedCode;
import static dev.lindsayhill.patient.service.api.FhirTestData.subject;
import static dev.lindsayhill.patient.service.api.FhirTestData.utc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirMedicationRequestDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.MedicationRequest;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.entity.json.MedicalRequestDosageInstruction;
import dev.lindsayhill.patient.service.api.model.enums.MedicationRequestStatus;
import dev.lindsayhill.patient.service.api.repository.MedicationRequestRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MedicationRequestServiceTest {

  @Mock private MedicationRequestRepository medicationRequestRepository;
  @Mock private PatientService patientService;
  @Mock private CarePartyService carePartyService;
  @Mock private TerminologyCodeService terminologyCodeService;

  @InjectMocks private MedicationRequestService medicationRequestService;

  @Captor private ArgumentCaptor<String> patientIdCaptor;

  @Captor private ArgumentCaptor<Long> patientPkCaptor;

  @Captor private ArgumentCaptor<String> idCaptor;

  @Captor private ArgumentCaptor<MedicationRequest> medicationRequestCaptor;
  @Captor private ArgumentCaptor<CareParty> carePartyCaptor;
  @Captor private ArgumentCaptor<TerminologyCode> codeCaptor;

  private final Patient patient = patient();
  private final CareParty requester = careParty("Practitioner", "dr-1", "Dr One");
  private final TerminologyCode metformin = savedCode(21L, SNOMED, "109081006", "Metformin");
  private final TerminologyCode insulin = savedCode(22L, SNOMED, "67866001", "Insulin");
  private final List<MedicalRequestDosageInstruction> dosage =
      List.of(MedicalRequestDosageInstruction.builder().text("Once daily").build());

  private FhirMedicationRequestDto dto(
      FhirCodingExtendedOptionalTextDto medication, String requesterReference) {
    return FhirMedicationRequestDto.builder()
        .id("m1")
        .status(MedicationRequestStatus.ACTIVE)
        .intent("order")
        .medicationCodeableConcept(medication)
        .subject(subject())
        .authoredOn(utc(2024, 2, 1))
        .requester(requesterReference == null ? null : reference(requesterReference, "Dr One"))
        .dosageInstruction(dosage)
        .build();
  }

  private MedicationRequest.MedicationRequestBuilder<?, ?> expectedBuilder() {
    return MedicationRequest.builder()
        .patient(patient)
        .medicationRequestId("m1")
        .status(MedicationRequestStatus.ACTIVE)
        .intent("order")
        .authoredOn(utc(2024, 2, 1))
        .dosageInstructions(dosage);
  }

  @Test
  void processMedicationRequest_new_savesWithRequesterAndCodes() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(requester);
    when(terminologyCodeService.findOrCreate(any())).thenAnswer(findOrCreateFrom(metformin));

    medicationRequestService.processMedicationRequest(
        dto(concept("Metformin 500 mg", coding("109081006", "Metformin")), "Practitioner/dr-1"));

    MedicationRequest expected =
        expectedBuilder().recordedText("Metformin 500 mg").requester(requester).build();
    expected.addCode(metformin);

    verify(patientService).findByPatientId(patientIdCaptor.capture());

    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);

    verify(medicationRequestRepository)
        .findByPatientPkAndMedicationRequestId(patientPkCaptor.capture(), idCaptor.capture());

    assertThat(patientPkCaptor.getValue()).isEqualTo(PATIENT_PK);

    assertThat(idCaptor.getValue()).isEqualTo("m1");
    verify(medicationRequestRepository).save(medicationRequestCaptor.capture());
    assertThat(medicationRequestCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);

    verify(carePartyService).findOrCreate(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue()).usingRecursiveComparison().isEqualTo(requester);

    verify(terminologyCodeService).findOrCreate(codeCaptor.capture());
    assertThat(codeCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(code(SNOMED, "109081006", "Metformin"));
  }

  @Test
  void processMedicationRequest_newWithoutTextOrRequester_usesCodingDisplay() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(terminologyCodeService.findOrCreate(any())).thenAnswer(findOrCreateFrom(metformin));

    medicationRequestService.processMedicationRequest(
        dto(concept(" ", coding("109081006", "Metformin")), null));

    MedicationRequest expected = expectedBuilder().recordedText("Metformin").build();
    expected.addCode(metformin);

    verify(medicationRequestRepository).save(medicationRequestCaptor.capture());
    assertThat(medicationRequestCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);
    verifyNoInteractions(carePartyService);
  }

  @Test
  void processMedicationRequest_existing_updatesFieldsAndSyncsCodes() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(requester);
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(metformin, insulin));
    MedicationRequest existing =
        MedicationRequest.builder()
            .pk(6L)
            .patient(patient)
            .medicationRequestId("m1")
            .status(MedicationRequestStatus.DRAFT)
            .intent("plan")
            .recordedText("Old")
            .authoredOn(utc(2023, 1, 1))
            .build();
    existing.addCode(insulin);
    when(medicationRequestRepository.findByPatientPkAndMedicationRequestId(PATIENT_PK, "m1"))
        .thenReturn(existing);

    medicationRequestService.processMedicationRequest(
        dto(concept("Metformin 500 mg", coding("109081006", "Metformin")), "Practitioner/dr-1"));

    // insulin is removed and metformin is added
    MedicationRequest expected =
        expectedBuilder().pk(6L).recordedText("Metformin 500 mg").requester(requester).build();
    expected.addCode(metformin);

    verify(medicationRequestRepository).save(medicationRequestCaptor.capture());
    assertThat(medicationRequestCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);
  }

  @Test
  void processMedicationRequest_patientNotFound_skips() {
    medicationRequestService.processMedicationRequest(
        dto(concept("Metformin", coding("109081006", "Metformin")), "Practitioner/dr-1"));

    verify(patientService).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(medicationRequestRepository, never()).save(any());
    verifyNoInteractions(carePartyService, terminologyCodeService);
  }

  @Test
  void processMedicationRequest_invalidRequesterReference_skips() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    medicationRequestService.processMedicationRequest(
        dto(concept("Metformin", coding("109081006", "Metformin")), "dr-1"));

    verifyNoInteractions(carePartyService, terminologyCodeService, medicationRequestRepository);
  }
}
