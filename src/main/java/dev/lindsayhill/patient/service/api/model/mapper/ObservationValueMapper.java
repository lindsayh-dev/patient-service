package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto.FhirCodingDisplayDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirObservationValueDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirPeriodDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirQuantityDto;
import dev.lindsayhill.patient.service.api.model.entity.ObservationValue;
import dev.lindsayhill.patient.service.api.model.enums.ObservationValueType;
import dev.lindsayhill.patient.service.api.util.JsonUtils;
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import org.apache.commons.lang3.StringUtils;
import tools.jackson.core.type.TypeReference;

/**
 * Maps the one {@code value[x]} set on an Observation or component to a {@link ObservationValue}.
 * Complex types keep their full JSON object as the raw value; primitive types are wrapped, e.g.
 * {@code {"valueString": "..."}}.
 */
public class ObservationValueMapper {

  private ObservationValueMapper() {}

  /** Returns the mapped value, or {@code null} if no {@code value[x]} is set. */
  public static ObservationValue toObservationValue(FhirObservationValueDto dto) {
    if (dto.getValueQuantity() != null) {
      FhirQuantityDto quantity = dto.getValueQuantity();
      return base(ObservationValueType.QUANTITY, toRaw(quantity))
          .numericValue(quantity.getValue())
          .valueUnit(quantity.getUnit())
          .valueSystem(quantity.getSystem())
          .valueCode(quantity.getCode())
          .build();
    }
    if (dto.getValueInteger() != null) {
      return base(ObservationValueType.INTEGER, Map.of("valueInteger", dto.getValueInteger()))
          .numericValue(BigDecimal.valueOf(dto.getValueInteger()))
          .build();
    }
    if (dto.getValueCodeableConcept() != null) {
      FhirCodingExtendedOptionalTextDto concept = dto.getValueCodeableConcept();
      FhirCodingDisplayDto coding = concept.getCoding().stream().findFirst().orElse(null);
      return base(ObservationValueType.CODEABLE_CONCEPT, toRaw(concept))
          .valueCode(coding == null ? null : coding.getCode())
          .valueSystem(coding == null ? null : coding.getSystem())
          .stringValue(
              StringUtils.isNotBlank(concept.getText())
                  ? concept.getText()
                  : coding == null ? null : coding.getDisplay())
          .build();
    }
    if (dto.getValueString() != null) {
      return base(ObservationValueType.STRING, Map.of("valueString", dto.getValueString()))
          .stringValue(dto.getValueString())
          .build();
    }
    if (dto.getValueBoolean() != null) {
      return base(ObservationValueType.BOOLEAN, Map.of("valueBoolean", dto.getValueBoolean()))
          .booleanValue(dto.getValueBoolean())
          .build();
    }
    if (dto.getValueDateTime() != null) {
      return base(
              ObservationValueType.DATE_TIME,
              Map.of("valueDateTime", toIsoString(dto.getValueDateTime())))
          .dateValue(dto.getValueDateTime())
          .build();
    }
    if (dto.getValueTime() != null) {
      return base(ObservationValueType.TIME, Map.of("valueTime", dto.getValueTime()))
          .stringValue(dto.getValueTime())
          .build();
    }
    if (dto.getValueRange() != null) {
      FhirQuantityDto low = dto.getValueRange().getLow();
      var builder = base(ObservationValueType.RANGE, toRaw(dto.getValueRange()));
      if (low != null) {
        builder
            .numericValue(low.getValue())
            .valueUnit(low.getUnit())
            .valueSystem(low.getSystem())
            .valueCode(low.getCode());
      }
      return builder.build();
    }
    if (dto.getValueRatio() != null) {
      return base(ObservationValueType.RATIO, dto.getValueRatio()).build();
    }
    if (dto.getValueSampledData() != null) {
      return base(ObservationValueType.SAMPLED_DATA, dto.getValueSampledData()).build();
    }
    if (dto.getValuePeriod() != null) {
      FhirPeriodDto period = dto.getValuePeriod();
      Map<String, Object> raw = new LinkedHashMap<>();
      if (period.getStart() != null) {
        raw.put("start", toIsoString(period.getStart()));
      }
      if (period.getEnd() != null) {
        raw.put("end", toIsoString(period.getEnd()));
      }
      // No date_value: a period has a start and an end, so read both from raw_value
      return base(ObservationValueType.PERIOD, raw).build();
    }
    return null;
  }

  private static ObservationValue.ObservationValueBuilder<?, ?> base(
      ObservationValueType type, Map<String, Object> rawValue) {
    return ObservationValue.builder().valueType(type).rawValue(rawValue);
  }

  /** Converts a value DTO to a JSON object map, without null fields. */
  private static Map<String, Object> toRaw(Object value) {
    Map<String, Object> raw = JsonUtils.convert(value, new TypeReference<>() {});
    raw.values().removeIf(Objects::isNull);
    return raw;
  }

  /** Formats a date-time for the raw JSON value, e.g. {@code 2025-01-05T08:00:00Z}. */
  private static String toIsoString(ZonedDateTime value) {
    return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(value);
  }
}
