package dev.lindsayhill.patient.service.api.config;

import static dev.lindsayhill.patient.service.api.FhirTestData.coding;
import static dev.lindsayhill.patient.service.api.FhirTestData.concept;
import static dev.lindsayhill.patient.service.api.FhirTestData.reference;
import static dev.lindsayhill.patient.service.api.FhirTestData.subject;
import static dev.lindsayhill.patient.service.api.FhirTestData.utc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import dev.lindsayhill.patient.service.api.model.dto.FhirBinaryDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirClinicalNoteDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirClinicalStatusCoding;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirClinicalStatusCodingDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirVerificationStatusCoding;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirVerificationStatusCodingDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirAttachmentDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirDocumentContentDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirMedicationRequestDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirObservationDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto.FhirPatientName;
import dev.lindsayhill.patient.service.api.model.dto.FhirPeriodDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirProcedureDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirProcedureDto.FhirProcedurePerformerDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirQuantityDto;
import dev.lindsayhill.patient.service.api.model.entity.json.MedicalRequestDosageInstruction;
import dev.lindsayhill.patient.service.api.model.entity.json.MedicalRequestDosageInstruction.MedicationRequestTiming;
import dev.lindsayhill.patient.service.api.model.entity.json.MedicalRequestDosageInstruction.MedicationRequestTimingRepeat;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalNoteStatus;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalStatus;
import dev.lindsayhill.patient.service.api.model.enums.DocumentReferenceStatus;
import dev.lindsayhill.patient.service.api.model.enums.Gender;
import dev.lindsayhill.patient.service.api.model.enums.MedicationRequestStatus;
import dev.lindsayhill.patient.service.api.model.enums.ObservationStatus;
import dev.lindsayhill.patient.service.api.model.enums.PatientNameType;
import dev.lindsayhill.patient.service.api.model.enums.PeriodUnitType;
import dev.lindsayhill.patient.service.api.model.enums.ProcedureStatus;
import dev.lindsayhill.patient.service.api.model.enums.VerificationStatus;
import dev.lindsayhill.patient.service.api.service.BinaryResourceService;
import dev.lindsayhill.patient.service.api.service.ClinicalNoteService;
import dev.lindsayhill.patient.service.api.service.ConditionService;
import dev.lindsayhill.patient.service.api.service.DocumentReferenceService;
import dev.lindsayhill.patient.service.api.service.MedicationRequestService;
import dev.lindsayhill.patient.service.api.service.ObservationService;
import dev.lindsayhill.patient.service.api.service.PatientService;
import dev.lindsayhill.patient.service.api.service.ProcedureService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.ZoneOffset;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class FhirPatientDataLoaderTest {

  private static final String VALID_FILE = "fhir/valid-resources.resources";
  private static final String INVALID_FILE = "fhir/invalid-resources.resources";

  @Mock private Validator validator;
  @Mock private PatientService patientService;
  @Mock private ConditionService conditionService;
  @Mock private MedicationRequestService medicationRequestService;
  @Mock private ObservationService observationService;
  @Mock private ProcedureService procedureService;
  @Mock private ClinicalNoteService clinicalNoteService;
  @Mock private BinaryResourceService binaryResourceService;
  @Mock private DocumentReferenceService documentReferenceService;
  @Mock private ConstraintViolation<Object> violation;

  @InjectMocks private FhirPatientDataLoader loader;

  @Captor private ArgumentCaptor<FhirPatientDto> patientCaptor;
  @Captor private ArgumentCaptor<FhirConditionDto> conditionCaptor;
  @Captor private ArgumentCaptor<FhirMedicationRequestDto> medicationRequestCaptor;
  @Captor private ArgumentCaptor<FhirObservationDto> observationCaptor;
  @Captor private ArgumentCaptor<FhirProcedureDto> procedureCaptor;
  @Captor private ArgumentCaptor<FhirClinicalNoteDto> clinicalNoteCaptor;
  @Captor private ArgumentCaptor<FhirBinaryDto> binaryCaptor;
  @Captor private ArgumentCaptor<FhirDocumentReferenceDto> documentReferenceCaptor;

  private void run(String file) throws Exception {
    ReflectionTestUtils.setField(loader, "fhirDataFile", file);
    loader.run(null);
  }

  @Test
  void run_validFile_handsEachResourceToItsService() throws Exception {
    run(VALID_FILE);

    verifyEachResourceHandedToItsService();
  }

  /** Captures the DTO each service received and compares it to the expected one. */
  private void verifyEachResourceHandedToItsService() {
    verify(patientService).processPatient(patientCaptor.capture());
    assertThat(patientCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(
            FhirPatientDto.builder()
                .id("p1")
                .fhirPatientNames(
                    List.of(
                        FhirPatientName.builder()
                            .nameType(PatientNameType.OFFICIAL)
                            .familyName("Smith")
                            .givenNames(List.of("Jane"))
                            .build()))
                .gender(Gender.FEMALE)
                .birthDate(utc(1985, 3, 12))
                .isActive(true)
                .build());

    verify(conditionService).processCondition(conditionCaptor.capture());
    assertThat(conditionCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(
            FhirConditionDto.builder()
                .id("c1")
                .clinicalStatus(
                    FhirClinicalStatusCoding.builder()
                        .coding(
                            Set.of(
                                FhirClinicalStatusCodingDto.builder()
                                    .system(
                                        "http://terminology.hl7.org/CodeSystem/condition-clinical")
                                    .code(ClinicalStatus.ACTIVE)
                                    .build()))
                        .build())
                .verificationStatus(
                    FhirVerificationStatusCoding.builder()
                        .coding(
                            Set.of(
                                FhirVerificationStatusCodingDto.builder()
                                    .system(
                                        "http://terminology.hl7.org/CodeSystem/condition-ver-status")
                                    .code(VerificationStatus.CONFIRMED)
                                    .build()))
                        .build())
                .code(
                    FhirCodingExtendedDto.builder()
                        .text("Type 2 diabetes")
                        .coding(Set.of(coding("44054006", "Diabetes")))
                        .build())
                .subject(subject())
                .onsetDateTime(utc(2020, 1, 1))
                .recorder(reference("Practitioner/dr-1", "Dr One"))
                .build());

    verify(medicationRequestService).processMedicationRequest(medicationRequestCaptor.capture());
    assertThat(medicationRequestCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(
            FhirMedicationRequestDto.builder()
                .id("m1")
                .status(MedicationRequestStatus.ACTIVE)
                .intent("order")
                .medicationCodeableConcept(
                    concept("Metformin 500 mg", coding("109081006", "Metformin")))
                .subject(subject())
                .authoredOn(utc(2024, 2, 1))
                .dosageInstruction(
                    List.of(
                        MedicalRequestDosageInstruction.builder()
                            .text("Once daily")
                            .timing(
                                MedicationRequestTiming.builder()
                                    .repeat(
                                        MedicationRequestTimingRepeat.builder()
                                            .frequency(1)
                                            .period(BigDecimal.ONE)
                                            .periodUnit(PeriodUnitType.DAY)
                                            .build())
                                    .build())
                            .build()))
                .build());

    verify(observationService).processObservation(observationCaptor.capture());
    assertThat(observationCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(
            FhirObservationDto.builder()
                .id("o1")
                .status(ObservationStatus.FINAL)
                .code(concept(null, coding("75367002", "BP")))
                .subject(subject())
                // 08:00 at +02:00 is read as 06:00 UTC
                .effectiveDateTime(ZonedDateTime.of(2024, 3, 1, 6, 0, 0, 0, ZoneOffset.UTC))
                .valueQuantity(
                    FhirQuantityDto.builder().value(new BigDecimal("120")).unit("mmHg").build())
                .build());

    verify(procedureService).processProcedure(procedureCaptor.capture());
    assertThat(procedureCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(
            FhirProcedureDto.builder()
                .id("pr1")
                .status(ProcedureStatus.COMPLETED)
                .code(concept(null, coding("80146002", "Appendectomy")))
                .subject(subject())
                .performedPeriod(
                    FhirPeriodDto.builder().start(utc(2024, 4, 1)).end(utc(2024, 4, 2)).build())
                .performer(
                    List.of(
                        FhirProcedurePerformerDto.builder()
                            .actor(reference("Practitioner/dr-1", null))
                            .build()))
                .build());

    verify(clinicalNoteService).processClinicalNote(clinicalNoteCaptor.capture());
    assertThat(clinicalNoteCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(
            FhirClinicalNoteDto.builder()
                .id("n1")
                .status(ClinicalNoteStatus.FINAL)
                .subject(subject())
                .date(utc(2024, 5, 1))
                .content("Patient is doing well.")
                .build());

    verify(binaryResourceService).processBinary(binaryCaptor.capture());
    assertThat(binaryCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(
            FhirBinaryDto.builder().id("b1").contentType("text/plain").data("aGVsbG8=").build());

    verify(documentReferenceService).processDocumentReference(documentReferenceCaptor.capture());
    assertThat(documentReferenceCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(
            FhirDocumentReferenceDto.builder()
                .id("d1")
                .status(DocumentReferenceStatus.CURRENT)
                .subject(subject())
                .date(utc(2024, 6, 1))
                .content(
                    List.of(
                        FhirDocumentContentDto.builder()
                            .attachment(
                                FhirAttachmentDto.builder()
                                    .contentType("text/plain")
                                    .url("Binary/b1")
                                    .build())
                            .build()))
                .build());
  }

  @Test
  void run_invalidLines_areSkipped() throws Exception {
    // Invalid JSON, missing/non-string/blank/unsupported resourceType, and a failed DTO conversion
    run(INVALID_FILE);

    verifyNoInteractions(
        patientService,
        conditionService,
        medicationRequestService,
        observationService,
        procedureService,
        clinicalNoteService,
        binaryResourceService,
        documentReferenceService);
  }

  @Test
  void run_validationViolations_areSkipped() throws Exception {
    doReturn(Set.of(violation)).when(validator).validate(any());

    run(VALID_FILE);

    verifyNoInteractions(
        patientService,
        conditionService,
        medicationRequestService,
        observationService,
        procedureService,
        clinicalNoteService,
        binaryResourceService,
        documentReferenceService);
  }

  @Test
  void run_dataIntegrityViolationOnPatientOrBinary_isLoggedAndLoadingContinues() {
    doThrow(new DataIntegrityViolationException("duplicate patientId"))
        .when(patientService)
        .processPatient(any());
    doThrow(new DataIntegrityViolationException("duplicate binaryId"))
        .when(binaryResourceService)
        .processBinary(any());

    assertThatNoException().isThrownBy(() -> run(VALID_FILE));

    verifyEachResourceHandedToItsService();
  }
}
