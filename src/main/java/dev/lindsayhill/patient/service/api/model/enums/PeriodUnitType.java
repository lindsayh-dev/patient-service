package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * FHIR Timing period units, from value set {@code http://hl7.org/fhir/ValueSet/units-of-time}.
 * {@link #getValue()} returns the FHIR (UCUM) code, which is also what's stored in the dosage
 * instruction JSON.
 */
@Getter
@RequiredArgsConstructor
public enum PeriodUnitType {
  @JsonProperty("s")
  SECOND("s", "Second"),

  @JsonProperty("min")
  MINUTE("min", "Minute"),

  @JsonProperty("h")
  HOUR("h", "Hour"),

  @JsonProperty("d")
  DAY("d", "Day"),

  @JsonProperty("wk")
  WEEK("wk", "Week"),

  @JsonProperty("mo")
  MONTH("mo", "Month"),

  @JsonProperty("a")
  YEAR("a", "Year");

  private final String value;
  private final String display;

  public String getValue() {
    return value;
  }

  public String getDisplay() {
    return display;
  }

  public static PeriodUnitType fromValue(String value) {
    for (PeriodUnitType unit : PeriodUnitType.values()) {
      if (unit.getValue().equalsIgnoreCase(value)) {
        return unit;
      }
    }
    throw new IllegalArgumentException("Unknown period unit value: " + value);
  }

  public static PeriodUnitType fromDisplay(String display) {
    for (PeriodUnitType unit : PeriodUnitType.values()) {
      if (unit.getDisplay().equalsIgnoreCase(display)) {
        return unit;
      }
    }
    throw new IllegalArgumentException("Unknown period unit display: " + display);
  }
}
