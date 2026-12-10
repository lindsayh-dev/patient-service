package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import java.time.ZonedDateTime;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

/**
 * The FHIR R4 {@code value[x]} choices shared by an Observation and its components. At most one
 * should be set.
 */
@SuperBuilder
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public abstract class FhirObservationValueDto {

  private @Valid FhirQuantityDto valueQuantity;

  private Integer valueInteger;

  private @Valid FhirCodingExtendedOptionalTextDto valueCodeableConcept;

  private String valueString;

  private Boolean valueBoolean;

  private ZonedDateTime valueDateTime;

  private String valueTime;

  private FhirRangeDto valueRange;

  private Map<String, Object> valueRatio;

  private Map<String, Object> valueSampledData;

  private @Valid FhirPeriodDto valuePeriod;

  /** How many of the {@code value[x]} fields are set. */
  @JsonIgnore
  public long getValueCount() {
    return Stream.of(
            valueQuantity,
            valueInteger,
            valueCodeableConcept,
            valueString,
            valueBoolean,
            valueDateTime,
            valueTime,
            valueRange,
            valueRatio,
            valueSampledData,
            valuePeriod)
        .filter(Objects::nonNull)
        .count();
  }
}
