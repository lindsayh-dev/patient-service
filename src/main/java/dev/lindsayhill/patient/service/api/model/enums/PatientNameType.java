package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * FHIR Patient name type codes, from code system {@code http://hl7.org/fhir/ValueSet/name-use}.
 * {@link #getValue()} returns the lowercase FHIR code.
 */
@Getter
@RequiredArgsConstructor
public enum PatientNameType {
  @JsonProperty("usual")
  USUAL("usual", "Usual", 7),

  @JsonProperty("official")
  OFFICIAL("official", "Official", 6),

  @JsonProperty("nickname")
  NICKNAME("nickname", "Nickname", 5),

  @JsonProperty("temp")
  TEMP("temp", "Temporary", 4),

  @JsonProperty("old")
  OLD("old", "Old", 3),

  @JsonProperty("maiden")
  MAIDEN("maiden", "Maiden", 2),

  @JsonProperty("anonymous")
  ANONYMOUS("anonymous", "Anonymous", 1);

  private final String value;
  private final String display;
  private final int priority;

  public String getValue() {
    return value;
  }

  public String getDisplay() {
    return display;
  }

  public int getPriority() {
    return priority;
  }

  public static PatientNameType fromValue(String value) {
    for (PatientNameType status : PatientNameType.values()) {
      if (status.getValue().equalsIgnoreCase(value)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown clinical note status value: " + value);
  }

  public static PatientNameType fromDisplay(String display) {
    for (PatientNameType status : PatientNameType.values()) {
      if (status.getDisplay().equalsIgnoreCase(display)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown clinical note status display: " + display);
  }
}
