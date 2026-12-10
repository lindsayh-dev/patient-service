package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * FHIR Observation status codes, from value set {@code
 * http://hl7.org/fhir/ValueSet/observation-status}. {@link #getValue()} returns the lowercase FHIR
 * code.
 */
@Getter
@RequiredArgsConstructor
public enum ObservationStatus {
  @JsonProperty("registered")
  REGISTERED("registered", "Registered"),

  @JsonProperty("preliminary")
  PRELIMINARY("preliminary", "Preliminary"),

  @JsonProperty("final")
  FINAL("final", "Final"),

  @JsonProperty("amended")
  AMENDED("amended", "Amended"),

  @JsonProperty("corrected")
  CORRECTED("corrected", "Corrected"),

  @JsonProperty("cancelled")
  CANCELLED("cancelled", "Cancelled"),

  @JsonProperty("entered-in-error")
  ENTERED_IN_ERROR("entered-in-error", "Entered in Error"),

  @JsonProperty("unknown")
  UNKNOWN("unknown", "Unknown");

  private final String value;
  private final String display;

  public String getValue() {
    return value;
  }

  public String getDisplay() {
    return display;
  }

  public static ObservationStatus fromValue(String value) {
    for (ObservationStatus status : ObservationStatus.values()) {
      if (status.getValue().equalsIgnoreCase(value)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown observation status value: " + value);
  }

  public static ObservationStatus fromDisplay(String display) {
    for (ObservationStatus status : ObservationStatus.values()) {
      if (status.getDisplay().equalsIgnoreCase(display)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown observation status display: " + display);
  }
}
