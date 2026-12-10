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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.lindsayhill.patient.service.api.model.dto.FhirObservationDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirObservationDto.FhirObservationComponentDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Observation;
import dev.lindsayhill.patient.service.api.model.entity.ObservationValue;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.ObservationStatus;
import dev.lindsayhill.patient.service.api.model.enums.ObservationValueType;
import dev.lindsayhill.patient.service.api.repository.ObservationRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ObservationServiceTest {

  @Mock private ObservationRepository observationRepository;
  @Mock private PatientService patientService;
  @Mock private CarePartyService carePartyService;
  @Mock private TerminologyCodeService terminologyCodeService;

  @InjectMocks private ObservationService observationService;

  @Captor private ArgumentCaptor<String> patientIdCaptor;

  @Captor private ArgumentCaptor<Long> patientPkCaptor;

  @Captor private ArgumentCaptor<String> idCaptor;

  @Captor private ArgumentCaptor<Observation> observationCaptor;
  @Captor private ArgumentCaptor<CareParty> carePartyCaptor;
  @Captor private ArgumentCaptor<TerminologyCode> codeCaptor;

  private final Patient patient = patient();
  private final CareParty performer = careParty("Practitioner", "dr-1", "Dr One");
  private final TerminologyCode bloodPressure = savedCode(31L, SNOMED, "75367002", "BP");
  private final TerminologyCode systolic = savedCode(32L, SNOMED, "271649006", "Systolic");
  private final TerminologyCode diastolic = savedCode(33L, SNOMED, "271650006", "Diastolic");
  private final TerminologyCode heartRate = savedCode(34L, SNOMED, "364075005", "Heart rate");

  private static FhirObservationDto dto(String text, List<String> performers) {
    return FhirObservationDto.builder()
        .id("o1")
        .status(ObservationStatus.FINAL)
        .code(concept(text, coding("75367002", "BP")))
        .subject(subject())
        .effectiveDateTime(utc(2024, 3, 1))
        .performer(performers.stream().map(ref -> reference(ref, "Dr One")).toList())
        .valueString("normal")
        .component(List.of(component("271649006", "Systolic", 120)))
        .build();
  }

  private static FhirObservationComponentDto component(String code, String display, int value) {
    return FhirObservationComponentDto.builder()
        .code(concept(null, coding(code, display)))
        .valueInteger(value)
        .build();
  }

  private static ObservationValue stringValue(String value) {
    return ObservationValue.builder()
        .valueType(ObservationValueType.STRING)
        .rawValue(Map.of("valueString", value))
        .stringValue(value)
        .build();
  }

  private static ObservationValue integerValue(int value, TerminologyCode code) {
    ObservationValue observationValue =
        ObservationValue.builder()
            .valueType(ObservationValueType.INTEGER)
            .rawValue(Map.of("valueInteger", value))
            .numericValue(BigDecimal.valueOf(value))
            .build();
    observationValue.addCode(code);
    return observationValue;
  }

  @Test
  void processObservation_new_savesWithFirstPerformerCodesAndValues() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(performer);
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(bloodPressure, systolic));

    observationService.processObservation(
        dto("Blood pressure", List.of("Practitioner/dr-1", "Practitioner/dr-2")));

    Observation expected =
        Observation.builder()
            .patient(patient)
            .performer(performer)
            .observationId("o1")
            .status(ObservationStatus.FINAL)
            .recordedText("Blood pressure")
            .effectiveDateTime(utc(2024, 3, 1))
            .build();
    expected.addCode(bloodPressure);
    expected.addValue(stringValue("normal"));
    expected.addValue(integerValue(120, systolic));

    verify(patientService).findByPatientId(patientIdCaptor.capture());

    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);

    verify(observationRepository)
        .findByPatientPkAndObservationId(patientPkCaptor.capture(), idCaptor.capture());

    assertThat(patientPkCaptor.getValue()).isEqualTo(PATIENT_PK);

    assertThat(idCaptor.getValue()).isEqualTo("o1");
    verify(observationRepository).save(observationCaptor.capture());
    assertThat(observationCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);

    verify(carePartyService).findOrCreate(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue()).usingRecursiveComparison().isEqualTo(performer);

    verify(terminologyCodeService, times(2)).findOrCreate(codeCaptor.capture());
    assertThat(codeCaptor.getAllValues())
        .usingRecursiveComparison()
        .isEqualTo(List.of(code(SNOMED, "75367002", "BP"), code(SNOMED, "271649006", "Systolic")));
  }

  @Test
  void processObservation_existing_updatesFieldsAndSyncsCodesAndValues() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(bloodPressure, systolic));
    Observation existing =
        Observation.builder()
            .pk(7L)
            .patient(patient)
            .performer(performer)
            .observationId("o1")
            .status(ObservationStatus.PRELIMINARY)
            .recordedText("Old")
            .build();
    existing.addCode(heartRate);
    existing.addValue(stringValue("high"));
    existing.addValue(integerValue(110, systolic));
    existing.addValue(integerValue(80, diastolic));
    when(observationRepository.findByPatientPkAndObservationId(PATIENT_PK, "o1"))
        .thenReturn(existing);

    // Blank text falls back to the coding display; no performer clears it
    observationService.processObservation(dto(" ", List.of()));

    // heartRate code and the diastolic value are removed; the own and systolic values are updated
    Observation expected =
        Observation.builder()
            .pk(7L)
            .patient(patient)
            .observationId("o1")
            .status(ObservationStatus.FINAL)
            .recordedText("BP")
            .effectiveDateTime(utc(2024, 3, 1))
            .build();
    expected.addCode(bloodPressure);
    expected.addValue(stringValue("normal"));
    expected.addValue(integerValue(120, systolic));

    verify(observationRepository).save(observationCaptor.capture());
    assertThat(observationCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);
    verifyNoInteractions(carePartyService);
  }

  @Test
  void processObservation_patientNotFound_skips() {
    observationService.processObservation(dto("Blood pressure", List.of("Practitioner/dr-1")));

    verify(patientService).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(observationRepository, never()).save(any());
    verifyNoInteractions(carePartyService, terminologyCodeService);
  }

  @Test
  void processObservation_invalidPerformerReference_skips() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    observationService.processObservation(dto("Blood pressure", List.of("dr-1")));

    verifyNoInteractions(carePartyService, terminologyCodeService, observationRepository);
  }
}
