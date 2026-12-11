package dev.lindsayhill.patient.service.api.util;

import static dev.lindsayhill.patient.service.api.FhirTestData.utc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.lindsayhill.patient.service.api.model.dto.FhirPeriodDto;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalNoteStatus;
import dev.lindsayhill.patient.service.api.model.enums.Gender;
import dev.lindsayhill.patient.service.api.model.enums.PeriodUnitType;
import dev.lindsayhill.patient.service.api.model.enums.ResourceType;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.Map;
import org.junit.jupiter.api.Test;

class JsonUtilsTest {

  @Test
  void fromJson_readsDateOnlyAndOffsetDateTimeAsUtc() {
    FhirPeriodDto period =
        JsonUtils.fromJson(
            "{\"start\":\"1985-03-12\",\"end\":\"2023-01-05T10:00:00+02:00\"}",
            FhirPeriodDto.class);

    assertThat(period)
        .usingRecursiveComparison()
        .isEqualTo(
            FhirPeriodDto.builder()
                .start(utc(1985, 3, 12))
                .end(ZonedDateTime.of(2023, 1, 5, 8, 0, 0, 0, ZoneOffset.UTC))
                .build());
  }

  @Test
  void fromJson_blankDate_isNull() {
    FhirPeriodDto period = JsonUtils.fromJson("{\"start\":\"  \"}", FhirPeriodDto.class);

    assertThat(period).usingRecursiveComparison().isEqualTo(new FhirPeriodDto());
  }

  @Test
  void convert_unparseableDate_throws() {
    assertThatThrownBy(() -> JsonUtils.convert(Map.of("start", "not-a-date"), FhirPeriodDto.class))
        .hasRootCauseInstanceOf(DateTimeParseException.class);
  }

  @Test
  void convert_enumIgnoresCase() {
    assertThat(JsonUtils.convert("FINAL", ClinicalNoteStatus.class))
        .isEqualTo(ClinicalNoteStatus.FINAL);
  }

  @Test
  void convert_unknownEnumWithDefault_isDefault() {
    assertThat(JsonUtils.convert("Encounter", ResourceType.class))
        .isEqualTo(ResourceType.UNSUPPORTED);
  }

  @Test
  void convert_periodUnit_readsFhirCode() {
    assertThat(JsonUtils.convert("d", PeriodUnitType.class)).isEqualTo(PeriodUnitType.DAY);
    assertThat(JsonUtils.convert("wk", PeriodUnitType.class)).isEqualTo(PeriodUnitType.WEEK);
    assertThat(JsonUtils.convert("a", PeriodUnitType.class)).isEqualTo(PeriodUnitType.YEAR);
  }

  @Test
  void convert_blankEnum_isNull() {
    assertThat(JsonUtils.convert("  ", Gender.class)).isNull();
  }
}
