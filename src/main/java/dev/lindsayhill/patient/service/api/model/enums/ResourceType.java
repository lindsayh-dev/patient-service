package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonEnumDefaultValue;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * FHIR resource types the service recognizes. Unknown values map to {@link #UNSUPPORTED} (enabled
 * in {@code JsonUtils}).
 */
public enum ResourceType {
  @JsonProperty("Patient")
  PATIENT,

  @JsonProperty("Observation")
  OBSERVATION,

  @JsonProperty("Condition")
  CONDITION,

  @JsonProperty("MedicationRequest")
  MEDICATION_REQUEST,

  @JsonProperty("Procedure")
  PROCEDURE,

  @JsonProperty("DocumentReference")
  DOCUMENT_REFERENCE,

  @JsonProperty("ClinicalNote")
  CLINICAL_NOTE,

  @JsonProperty("Binary")
  BINARY,

  @JsonEnumDefaultValue
  UNSUPPORTED
}
