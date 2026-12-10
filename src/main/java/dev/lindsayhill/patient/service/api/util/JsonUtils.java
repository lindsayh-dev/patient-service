package dev.lindsayhill.patient.service.api.util;

import dev.lindsayhill.patient.service.api.exception.FhirPatientDataException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;
import tools.jackson.core.JsonParser;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationContext;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.ValueDeserializer;
import tools.jackson.databind.cfg.CoercionAction;
import tools.jackson.databind.cfg.CoercionInputShape;
import tools.jackson.databind.cfg.EnumFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.module.SimpleModule;
import tools.jackson.databind.type.LogicalType;

/**
 * Static JSON helpers backed by one shared, thread-safe {@link JsonMapper}. Safe to call from
 * parallel streams.
 *
 * <p>{@link ZonedDateTime} fields are parsed in UTC from both FHIR date shapes: date only ({@code
 * 1985-03-12}, read as start of day UTC) and date-time with offset ({@code 2023-01-05T10:00:00Z}).
 */
@UtilityClass
public final class JsonUtils {

  private static final JsonMapper JSON_MAPPER =
      JsonMapper.builder()
          .addModule(
              new SimpleModule()
                  .addDeserializer(ZonedDateTime.class, new UtcZonedDateTimeDeserializer()))
          // Unknown enum values map to the constant marked @JsonEnumDefaultValue (if any)
          .enable(EnumFeature.READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE)
          // Enum values match regardless of case, e.g. "patient" -> PATIENT
          .enable(MapperFeature.ACCEPT_CASE_INSENSITIVE_ENUMS)
          // Show source location in exceptions
          .enable(StreamReadFeature.INCLUDE_SOURCE_IN_LOCATION)
          // Empty or whitespace-only enum values are treated as not provided (null)
          .withCoercionConfig(
              LogicalType.Enum,
              config ->
                  config
                      .setCoercion(CoercionInputShape.EmptyString, CoercionAction.AsNull)
                      .setAcceptBlankAsEmpty(true))
          .build();

  /** Parses JSON into a non-generic type, e.g. {@code fromJson(json, FhirPatient.class)}. */
  public static <T> T fromJson(String json, Class<T> type) {
    return JSON_MAPPER.readValue(json, type);
  }

  /**
   * Parses JSON into a generic type, e.g. {@code fromJson(json, new TypeReference<Map<String,
   * Object>>() {})}.
   */
  public static <T> T fromJson(String json, TypeReference<T> type) {
    return JSON_MAPPER.readValue(json, type);
  }

  /** Converts an already-parsed value (such as a {@code Map}) into a non-generic type. */
  public static <T> T convert(Object value, Class<T> type) {
    return JSON_MAPPER.convertValue(value, type);
  }

  /** Converts an already-parsed value (such as a {@code Map}) into a generic type. */
  public static <T> T convert(Object value, TypeReference<T> type) {
    return JSON_MAPPER.convertValue(value, type);
  }

  /** Reads a FHIR date or date-time string as a {@link ZonedDateTime} in UTC. */
  private static final class UtcZonedDateTimeDeserializer extends ValueDeserializer<ZonedDateTime> {

    @Override
    public ZonedDateTime deserialize(JsonParser parser, DeserializationContext ctxt) {
      String text = parser.getValueAsString();
      if (StringUtils.isBlank(text)) {
        return null;
      }
      text = text.trim();
      try {
        // Date-time with offset, e.g. 2023-01-05T10:00:00Z
        return OffsetDateTime.parse(text).atZoneSameInstant(ZoneOffset.UTC);
      } catch (DateTimeParseException dateTimeError) {
        try {
          // Date only, e.g. 1985-03-12
          return LocalDate.parse(text).atStartOfDay(ZoneOffset.UTC);
        } catch (DateTimeParseException ex) {
          throw new FhirPatientDataException("Unable to parse date/time: " + text, ex);
        }
      }
    }
  }
}
