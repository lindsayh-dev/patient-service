package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_ID;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_PK;
import static dev.lindsayhill.patient.service.api.FhirTestData.SNOMED;
import static dev.lindsayhill.patient.service.api.FhirTestData.careParty;
import static dev.lindsayhill.patient.service.api.FhirTestData.code;
import static dev.lindsayhill.patient.service.api.FhirTestData.coding;
import static dev.lindsayhill.patient.service.api.FhirTestData.findOrCreateFrom;
import static dev.lindsayhill.patient.service.api.FhirTestData.patient;
import static dev.lindsayhill.patient.service.api.FhirTestData.reference;
import static dev.lindsayhill.patient.service.api.FhirTestData.savedCode;
import static dev.lindsayhill.patient.service.api.FhirTestData.utc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirClinicalStatusCoding;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirClinicalStatusCodingDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirVerificationStatusCoding;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirVerificationStatusCodingDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Condition;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalStatus;
import dev.lindsayhill.patient.service.api.model.enums.ConditionCodeType;
import dev.lindsayhill.patient.service.api.model.enums.VerificationStatus;
import dev.lindsayhill.patient.service.api.repository.ConditionRepository;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConditionServiceTest {

  private static final String CLINICAL = "http://terminology.hl7.org/CodeSystem/condition-clinical";
  private static final String VERIFICATION =
      "http://terminology.hl7.org/CodeSystem/condition-ver-status";

  @Mock private ConditionRepository conditionRepository;
  @Mock private PatientService patientService;
  @Mock private CarePartyService carePartyService;
  @Mock private TerminologyCodeService terminologyCodeService;

  @InjectMocks private ConditionService conditionService;

  @Captor private ArgumentCaptor<String> patientIdCaptor;

  @Captor private ArgumentCaptor<Long> patientPkCaptor;

  @Captor private ArgumentCaptor<String> idCaptor;

  @Captor private ArgumentCaptor<Condition> conditionCaptor;
  @Captor private ArgumentCaptor<CareParty> carePartyCaptor;
  @Captor private ArgumentCaptor<TerminologyCode> codeCaptor;

  private final Patient patient = patient();
  private final CareParty recorder = careParty("Practitioner", "dr-1", "Dr One");
  private final TerminologyCode diabetes = savedCode(11L, SNOMED, "44054006", "Diabetes");
  private final TerminologyCode active =
      savedCode(
          12L, CLINICAL, ClinicalStatus.ACTIVE.getValue(), ClinicalStatus.ACTIVE.getDisplay());
  private final TerminologyCode confirmed =
      savedCode(
          13L,
          VERIFICATION,
          VerificationStatus.CONFIRMED.getValue(),
          VerificationStatus.CONFIRMED.getDisplay());

  private static FhirConditionDto dto(String subject, String recorder, ZonedDateTime abatement) {
    return FhirConditionDto.builder()
        .id("c1")
        .clinicalStatus(
            FhirClinicalStatusCoding.builder()
                .coding(
                    Set.of(
                        FhirClinicalStatusCodingDto.builder()
                            .system(CLINICAL)
                            .code(ClinicalStatus.ACTIVE)
                            .build()))
                .build())
        .verificationStatus(
            FhirVerificationStatusCoding.builder()
                .coding(
                    Set.of(
                        FhirVerificationStatusCodingDto.builder()
                            .system(VERIFICATION)
                            .code(VerificationStatus.CONFIRMED)
                            .build()))
                .build())
        .code(
            FhirCodingExtendedDto.builder()
                .text("Type 2 diabetes")
                .coding(Set.of(coding("44054006", "Diabetes")))
                .build())
        .subject(reference(subject, null))
        .recorder(reference(recorder, "Dr One"))
        .onsetDateTime(utc(2020, 1, 1))
        .abatementDateTime(abatement)
        .build();
  }

  private void stubPatientAndRecorder() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(recorder);
  }

  @Test
  void processCondition_new_savesConditionWithTypedCodes() {
    stubPatientAndRecorder();
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(diabetes, active, confirmed));

    conditionService.processCondition(dto("Patient/p1", "Practitioner/dr-1", null));

    Condition expected =
        Condition.builder()
            .patient(patient)
            .recorder(recorder)
            .conditionId("c1")
            .onsetDateTime(utc(2020, 1, 1))
            .recordedText("Type 2 diabetes")
            .build();
    expected.addCode(diabetes, ConditionCodeType.CONDITION_CODE);
    expected.addCode(active, ConditionCodeType.CLINICAL_STATUS);
    expected.addCode(confirmed, ConditionCodeType.VERIFICATION_STATUS);

    verify(patientService).findByPatientId(patientIdCaptor.capture());

    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);

    verify(conditionRepository)
        .findByPatientPkAndConditionId(patientPkCaptor.capture(), idCaptor.capture());

    assertThat(patientPkCaptor.getValue()).isEqualTo(PATIENT_PK);

    assertThat(idCaptor.getValue()).isEqualTo("c1");
    verify(conditionRepository).save(conditionCaptor.capture());
    assertThat(conditionCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);

    verify(carePartyService).findOrCreate(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue()).usingRecursiveComparison().isEqualTo(recorder);

    verify(terminologyCodeService, times(3)).findOrCreate(codeCaptor.capture());
    assertThat(codeCaptor.getAllValues())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(
            List.of(
                code(SNOMED, "44054006", "Diabetes"),
                code(
                    CLINICAL, ClinicalStatus.ACTIVE.getValue(), ClinicalStatus.ACTIVE.getDisplay()),
                code(
                    VERIFICATION,
                    VerificationStatus.CONFIRMED.getValue(),
                    VerificationStatus.CONFIRMED.getDisplay())));
  }

  @Test
  void processCondition_existing_updatesAbatementAndSyncsCodes() {
    stubPatientAndRecorder();
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(diabetes, active, confirmed));
    TerminologyCode stale = savedCode(14L, SNOMED, "73211009", "Diabetes mellitus");
    Condition existing =
        Condition.builder()
            .pk(5L)
            .patient(patient)
            .recorder(recorder)
            .conditionId("c1")
            .onsetDateTime(utc(2020, 1, 1))
            .recordedText("Type 2 diabetes")
            .build();
    existing.addCode(stale, ConditionCodeType.CONDITION_CODE);
    existing.addCode(diabetes, ConditionCodeType.CONDITION_CODE);
    existing.addCode(confirmed, ConditionCodeType.CLINICAL_STATUS);
    when(conditionRepository.findByPatientPkAndConditionId(PATIENT_PK, "c1")).thenReturn(existing);

    conditionService.processCondition(dto("Patient/p1", "Practitioner/dr-1", utc(2024, 6, 1)));

    // stale is removed, diabetes is kept, confirmed's type is corrected, active is added
    Condition expected =
        Condition.builder()
            .pk(5L)
            .patient(patient)
            .recorder(recorder)
            .conditionId("c1")
            .onsetDateTime(utc(2020, 1, 1))
            .abatementDateTime(utc(2024, 6, 1))
            .recordedText("Type 2 diabetes")
            .build();
    expected.addCode(diabetes, ConditionCodeType.CONDITION_CODE);
    expected.addCode(active, ConditionCodeType.CLINICAL_STATUS);
    expected.addCode(confirmed, ConditionCodeType.VERIFICATION_STATUS);

    verify(conditionRepository).save(conditionCaptor.capture());
    assertThat(conditionCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);
  }

  @Test
  void processCondition_patientNotFound_skips() {
    conditionService.processCondition(dto("Patient/p1", "Practitioner/dr-1", null));

    verify(patientService).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(conditionRepository, never()).save(any());
    verifyNoInteractions(carePartyService, terminologyCodeService);
  }

  @Test
  void processCondition_invalidSubjectReference_skips() {
    conditionService.processCondition(dto("p1", "Practitioner/dr-1", null));

    verifyNoInteractions(
        patientService, carePartyService, terminologyCodeService, conditionRepository);
  }

  @Test
  void processCondition_invalidRecorderReference_skips() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    conditionService.processCondition(dto("Patient/p1", "dr-1", null));

    verifyNoInteractions(carePartyService, terminologyCodeService, conditionRepository);
  }
}
