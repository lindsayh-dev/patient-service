package dev.lindsayhill.patient.service.api.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * The FHIR R4 {@code Observation.value[x]} type an observation value was read from. {@link
 * #getFhirType()} returns the FHIR type name, e.g. {@code Quantity} for {@code valueQuantity}.
 */
@Getter
@RequiredArgsConstructor
public enum ObservationValueType {
  QUANTITY("Quantity"),
  INTEGER("Integer"),
  CODEABLE_CONCEPT("CodeableConcept"),
  STRING("String"),
  BOOLEAN("Boolean"),
  DATE_TIME("DateTime"),
  TIME("Time"),
  RANGE("Range"),
  RATIO("Ratio"),
  SAMPLED_DATA("SampledData"),
  PERIOD("Period");

  private final String fhirType;
}
