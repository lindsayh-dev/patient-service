package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * FHIR MedicationRequest status codes, from value set {@code
 * http://hl7.org/fhir/ValueSet/medicationrequest-status}. {@link #getValue()} returns the lowercase
 * FHIR code.
 */
@Getter
@RequiredArgsConstructor
public enum MedicationRequestStatus {
  @JsonProperty("active")
  ACTIVE("active", "Active"),

  @JsonProperty("on-hold")
  ON_HOLD("on-hold", "On Hold"),

  @JsonProperty("ended")
  ENDED("ended", "Ended"),

  @JsonProperty("stopped")
  STOPPED("stopped", "Stopped"),

  @JsonProperty("completed")
  COMPLETED("completed", "Completed"),

  @JsonProperty("entered-in-error")
  ENTERED_IN_ERROR("entered-in-error", "Entered in Error"),

  @JsonProperty("draft")
  DRAFT("draft", "Draft"),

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

  public static MedicationRequestStatus fromValue(String value) {
    for (MedicationRequestStatus status : MedicationRequestStatus.values()) {
      if (status.getValue().equalsIgnoreCase(value)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown medication request status value: " + value);
  }

  public static MedicationRequestStatus fromDisplay(String display) {
    for (MedicationRequestStatus status : MedicationRequestStatus.values()) {
      if (status.getDisplay().equalsIgnoreCase(display)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown medication request status display: " + display);
  }
}
