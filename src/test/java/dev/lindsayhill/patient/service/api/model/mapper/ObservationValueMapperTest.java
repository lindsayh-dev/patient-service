package dev.lindsayhill.patient.service.api.model.mapper;

import static dev.lindsayhill.patient.service.api.FhirTestData.SNOMED;
import static dev.lindsayhill.patient.service.api.FhirTestData.coding;
import static dev.lindsayhill.patient.service.api.FhirTestData.concept;
import static org.assertj.core.api.Assertions.assertThat;

import dev.lindsayhill.patient.service.api.model.dto.FhirObservationDto.FhirObservationComponentDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirPeriodDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirQuantityDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirRangeDto;
import dev.lindsayhill.patient.service.api.model.entity.ObservationValue;
import dev.lindsayhill.patient.service.api.model.enums.ObservationValueType;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ObservationValueMapperTest {

  private static final String UCUM = "http://unitsofmeasure.org";
  private static final ZonedDateTime START =
      ZonedDateTime.of(2025, 1, 5, 8, 0, 0, 0, ZoneOffset.UTC);
  private static final ZonedDateTime END = START.plusHours(1);

  private static FhirObservationComponentDto.FhirObservationComponentDtoBuilder<?, ?> dto() {
    return FhirObservationComponentDto.builder();
  }

  private static ObservationValue.ObservationValueBuilder<?, ?> value(
      ObservationValueType type, Map<String, Object> rawValue) {
    return ObservationValue.builder().valueType(type).rawValue(rawValue);
  }

  private static FhirQuantityDto quantity(String value) {
    return FhirQuantityDto.builder()
        .value(new BigDecimal(value))
        .unit("mmHg")
        .system(UCUM)
        .code("mm[Hg]")
        .build();
  }

  private static Map<String, Object> rawQuantity(String value) {
    return Map.of("value", new BigDecimal(value), "unit", "mmHg", "system", UCUM, "code", "mm[Hg]");
  }

  static Stream<Arguments> values() {
    Map<String, Object> rawCoding = Map.of("system", SNOMED, "code", "260385009", "display", "Neg");
    return Stream.of(
        Arguments.of(
            "quantity",
            dto().valueQuantity(quantity("120.5")).build(),
            value(ObservationValueType.QUANTITY, rawQuantity("120.5"))
                .numericValue(new BigDecimal("120.5"))
                .valueUnit("mmHg")
                .valueSystem(UCUM)
                .valueCode("mm[Hg]")
                .build()),
        Arguments.of(
            "integer",
            dto().valueInteger(7).build(),
            value(ObservationValueType.INTEGER, Map.of("valueInteger", 7))
                .numericValue(BigDecimal.valueOf(7))
                .build()),
        Arguments.of(
            "codeable concept with text",
            dto().valueCodeableConcept(concept("Negative", coding("260385009", "Neg"))).build(),
            value(
                    ObservationValueType.CODEABLE_CONCEPT,
                    Map.of("coding", List.of(rawCoding), "text", "Negative"))
                .valueCode("260385009")
                .valueSystem(SNOMED)
                .stringValue("Negative")
                .build()),
        Arguments.of(
            "codeable concept without text uses the coding display",
            dto().valueCodeableConcept(concept(null, coding("260385009", "Neg"))).build(),
            value(ObservationValueType.CODEABLE_CONCEPT, Map.of("coding", List.of(rawCoding)))
                .valueCode("260385009")
                .valueSystem(SNOMED)
                .stringValue("Neg")
                .build()),
        Arguments.of(
            "string",
            dto().valueString("clear").build(),
            value(ObservationValueType.STRING, Map.of("valueString", "clear"))
                .stringValue("clear")
                .build()),
        Arguments.of(
            "boolean",
            dto().valueBoolean(true).build(),
            value(ObservationValueType.BOOLEAN, Map.of("valueBoolean", true))
                .booleanValue(true)
                .build()),
        Arguments.of(
            "date time",
            dto().valueDateTime(START).build(),
            value(ObservationValueType.DATE_TIME, Map.of("valueDateTime", "2025-01-05T08:00:00Z"))
                .dateValue(START)
                .build()),
        Arguments.of(
            "time",
            dto().valueTime("08:30:00").build(),
            value(ObservationValueType.TIME, Map.of("valueTime", "08:30:00"))
                .stringValue("08:30:00")
                .build()),
        Arguments.of(
            "range with low uses the low quantity",
            dto()
                .valueRange(
                    FhirRangeDto.builder().low(quantity("80")).high(quantity("120")).build())
                .build(),
            value(
                    ObservationValueType.RANGE,
                    Map.of("low", rawQuantity("80"), "high", rawQuantity("120")))
                .numericValue(new BigDecimal("80"))
                .valueUnit("mmHg")
                .valueSystem(UCUM)
                .valueCode("mm[Hg]")
                .build()),
        Arguments.of(
            "range without low",
            dto().valueRange(FhirRangeDto.builder().high(quantity("120")).build()).build(),
            value(ObservationValueType.RANGE, Map.of("high", rawQuantity("120"))).build()),
        Arguments.of(
            "ratio",
            dto().valueRatio(Map.of("numerator", Map.of("value", 1))).build(),
            value(ObservationValueType.RATIO, Map.of("numerator", Map.of("value", 1))).build()),
        Arguments.of(
            "sampled data",
            dto().valueSampledData(Map.of("data", "1 2 3")).build(),
            value(ObservationValueType.SAMPLED_DATA, Map.of("data", "1 2 3")).build()),
        Arguments.of(
            "period",
            dto().valuePeriod(FhirPeriodDto.builder().start(START).end(END).build()).build(),
            value(
                    ObservationValueType.PERIOD,
                    Map.of("start", "2025-01-05T08:00:00Z", "end", "2025-01-05T09:00:00Z"))
                .build()),
        Arguments.of(
            "period with only an end",
            dto().valuePeriod(FhirPeriodDto.builder().end(END).build()).build(),
            value(ObservationValueType.PERIOD, Map.of("end", "2025-01-05T09:00:00Z")).build()));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("values")
  void toObservationValue_mapsEachValueType(
      String name, FhirObservationComponentDto dto, ObservationValue expected) {
    assertThat(ObservationValueMapper.toObservationValue(dto))
        .usingRecursiveComparison()
        .isEqualTo(expected);
  }

  @Test
  void toObservationValue_noValue_returnsNull() {
    assertThat(ObservationValueMapper.toObservationValue(dto().build())).isNull();
  }
}
