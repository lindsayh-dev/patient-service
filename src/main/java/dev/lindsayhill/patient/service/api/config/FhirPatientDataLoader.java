package dev.lindsayhill.patient.service.api.config;

import dev.lindsayhill.patient.service.api.model.dto.FhirBinaryDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirClinicalNoteDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirMedicationRequestDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirObservationDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirProcedureDto;
import dev.lindsayhill.patient.service.api.model.enums.ResourceType;
import dev.lindsayhill.patient.service.api.service.BinaryResourceService;
import dev.lindsayhill.patient.service.api.service.ClinicalNoteService;
import dev.lindsayhill.patient.service.api.service.ConditionService;
import dev.lindsayhill.patient.service.api.service.DocumentReferenceService;
import dev.lindsayhill.patient.service.api.service.MedicationRequestService;
import dev.lindsayhill.patient.service.api.service.ObservationService;
import dev.lindsayhill.patient.service.api.service.PatientService;
import dev.lindsayhill.patient.service.api.service.ProcedureService;
import dev.lindsayhill.patient.service.api.util.JsonUtils;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;

@Component
@RequiredArgsConstructor
@Slf4j
public class FhirPatientDataLoader implements ApplicationRunner {

  @Value("${patient-service-api.fhir-data-file}")
  private String fhirDataFile;

  private final Validator validator;
  private final PatientService patientService;
  private final ConditionService conditionService;
  private final MedicationRequestService medicationRequestService;
  private final ObservationService observationService;
  private final ProcedureService procedureService;
  private final ClinicalNoteService clinicalNoteService;
  private final BinaryResourceService binaryResourceService;
  private final DocumentReferenceService documentReferenceService;

  @Override
  public void run(ApplicationArguments args) throws Exception {
    var resource = new ClassPathResource(fhirDataFile);

    List<String> lines;
    try (var reader =
        new BufferedReader(
            new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
      lines = reader.lines().filter(line -> !line.isBlank()).toList();
    }

    lines.forEach(line -> {
      Map<String, Object> fhirResource = getFhirResourceMap(line);
      if (fhirResource == null) {
        // If invalid JSON, skip line
        return;
      }
      ResourceType resourceType = toResourceType(fhirResource.get("resourceType"));
      switch (resourceType) {
        case PATIENT -> processPatient(fhirResource, line);
        case CONDITION -> processCondition(fhirResource, line);
        case MEDICATION_REQUEST -> processMedicationRequest(fhirResource, line);
        case OBSERVATION -> processObservation(fhirResource, line);
        case PROCEDURE -> processProcedure(fhirResource, line);
        case CLINICAL_NOTE -> processClinicalNote(fhirResource, line);
        case BINARY -> processBinary(fhirResource, line);
        case DOCUMENT_REFERENCE -> processDocumentReference(fhirResource, line);
        case UNSUPPORTED -> log.warn("Unsupported resource type={}", resourceType);
        case null, default -> log.warn("No resourceType={} for line={}", resourceType, line);
      }
    });
  }

  /** Resolves the {@code resourceType} value of a FHIR resource. */
  private static ResourceType toResourceType(Object rawType) {
    if (rawType == null) {
      return null;
    }
    if (!(rawType instanceof String s)) {
      return ResourceType.UNSUPPORTED;
    }
    return JsonUtils.convert(StringUtils.trimToNull(s), ResourceType.class);
  }

  /*
   * Converts a JSON string to a map.
   */
  private Map<String, Object> getFhirResourceMap(String line) {
    try {
      return JsonUtils.fromJson(line, new TypeReference<>() {});
    } catch (JacksonException ex) {
      log.warn("Invalid JSON, line={}", line, ex);
      return null;
    }
  }

  /**
   * Converts a parsed FHIR Patient resource to a {@link FhirPatientDto}, validates it, and hands it
   * to {@link PatientService#processPatient}. Invalid resources are logged and skipped.
   */
  private void processPatient(Map<String, Object> fhirResource, String line) {
    FhirPatientDto fhirPatientDto = toDto(fhirResource, line, FhirPatientDto.class);
    if (fhirPatientDto == null || !isValid(fhirPatientDto, line)) {
      return;
    }
    try {
      // Inserts a new patient, or merges names/gender/isActive into an existing one
      patientService.processPatient(fhirPatientDto);
    } catch (DataIntegrityViolationException ex) {
      // Surfaces on commit, after the transactional service call, e.g. a duplicate patientId
      log.warn("Failed to save patientId={}, skipping", fhirPatientDto.getId(), ex);
    }
  }

  /**
   * Converts a parsed FHIR Condition resource to a {@link FhirConditionDto}, validates it, and
   * hands it to {@link ConditionService#processCondition}. Invalid resources are logged and
   * skipped.
   */
  private void processCondition(Map<String, Object> fhirResource, String line) {
    FhirConditionDto fhirConditionDto = toDto(fhirResource, line, FhirConditionDto.class);
    if (fhirConditionDto == null || !isValid(fhirConditionDto, line)) {
      return;
    }
    conditionService.processCondition(fhirConditionDto);
  }

  /**
   * Converts a parsed FHIR MedicationRequest resource to a {@link FhirMedicationRequestDto},
   * validates it, and hands it to {@link MedicationRequestService#processMedicationRequest}.
   * Invalid resources are logged and skipped.
   */
  private void processMedicationRequest(Map<String, Object> fhirResource, String line) {
    FhirMedicationRequestDto fhirMedicationRequestDto =
        toDto(fhirResource, line, FhirMedicationRequestDto.class);
    if (fhirMedicationRequestDto == null || !isValid(fhirMedicationRequestDto, line)) {
      return;
    }
    medicationRequestService.processMedicationRequest(fhirMedicationRequestDto);
  }

  /**
   * Converts a parsed FHIR Observation resource to a {@link FhirObservationDto}, validates it, and
   * hands it to {@link ObservationService#processObservation}. Invalid resources are logged and
   * skipped.
   */
  private void processObservation(Map<String, Object> fhirResource, String line) {
    FhirObservationDto fhirObservationDto = toDto(fhirResource, line, FhirObservationDto.class);
    if (fhirObservationDto == null || !isValid(fhirObservationDto, line)) {
      return;
    }
    observationService.processObservation(fhirObservationDto);
  }

  /**
   * Converts a parsed FHIR Procedure resource to a {@link FhirProcedureDto}, validates it, and
   * hands it to {@link ProcedureService#processProcedure}. Invalid resources are logged and
   * skipped.
   */
  private void processProcedure(Map<String, Object> fhirResource, String line) {
    FhirProcedureDto fhirProcedureDto = toDto(fhirResource, line, FhirProcedureDto.class);
    if (fhirProcedureDto == null || !isValid(fhirProcedureDto, line)) {
      return;
    }
    procedureService.processProcedure(fhirProcedureDto);
  }

  /**
   * Converts a parsed FHIR ClinicalNote resource to a {@link FhirClinicalNoteDto}, validates it,
   * and hands it to {@link ClinicalNoteService#processClinicalNote}. Invalid resources are logged
   * and skipped.
   */
  private void processClinicalNote(Map<String, Object> fhirResource, String line) {
    FhirClinicalNoteDto fhirClinicalNoteDto = toDto(fhirResource, line, FhirClinicalNoteDto.class);
    if (fhirClinicalNoteDto == null || !isValid(fhirClinicalNoteDto, line)) {
      return;
    }
    clinicalNoteService.processClinicalNote(fhirClinicalNoteDto);
  }

  /**
   * Converts a parsed FHIR Binary resource to a {@link FhirBinaryDto}, validates it, and hands it
   * to {@link BinaryResourceService#processBinary}. Invalid resources are logged and skipped.
   */
  private void processBinary(Map<String, Object> fhirResource, String line) {
    FhirBinaryDto fhirBinaryDto = toDto(fhirResource, line, FhirBinaryDto.class);
    if (fhirBinaryDto == null || !isValid(fhirBinaryDto, line)) {
      return;
    }
    try {
      binaryResourceService.processBinary(fhirBinaryDto);
    } catch (DataIntegrityViolationException ex) {
      // Surfaces on commit, after the transactional service call, e.g. a duplicate binaryId
      log.warn("Failed to save binaryId={}, skipping", fhirBinaryDto.getId(), ex);
    }
  }

  /**
   * Converts a parsed FHIR DocumentReference resource to a {@link FhirDocumentReferenceDto},
   * validates it, and hands it to {@link DocumentReferenceService#processDocumentReference}.
   * Invalid resources are logged and skipped.
   */
  private void processDocumentReference(Map<String, Object> fhirResource, String line) {
    FhirDocumentReferenceDto fhirDocumentReferenceDto =
        toDto(fhirResource, line, FhirDocumentReferenceDto.class);
    if (fhirDocumentReferenceDto == null || !isValid(fhirDocumentReferenceDto, line)) {
      return;
    }
    documentReferenceService.processDocumentReference(fhirDocumentReferenceDto);
  }

  /** Converts a parsed FHIR resource to the given DTO type, or {@code null} if conversion fails. */
  private <T> T toDto(Map<String, Object> fhirResource, String line, Class<T> type) {
    try {
      T dto = JsonUtils.convert(fhirResource, type);
      log.debug("{}={}", type.getSimpleName(), dto);
      return dto;
    } catch (IllegalArgumentException | JacksonException ex) {
      log.warn("Failed to convert {} from JSON={}", type.getSimpleName(), line, ex);
      return null;
    }
  }

  private <T> boolean isValid(T dto, String line) {
    Set<ConstraintViolation<T>> violations = validator.validate(dto);
    if (!violations.isEmpty()) {
      String errors =
          violations.stream()
              .map(v -> v.getPropertyPath() + ": " + v.getMessage())
              .sorted()
              .collect(Collectors.joining("; "));
      log.warn("Invalid {}, errors=[{}], JSON={}", dto.getClass().getSimpleName(), errors, line);
      return false;
    }
    return true;
  }
}
