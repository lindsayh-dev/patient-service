package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * FHIR Condition clinical status codes, from code system {@code
 * http://terminology.hl7.org/CodeSystem/condition-clinical}. {@link #getValue()} returns the
 * lowercase FHIR code.
 */
@Getter
@RequiredArgsConstructor
public enum ClinicalStatus {
  @JsonProperty("active")
  ACTIVE("active", "Active"),

  @JsonProperty("recurrence")
  RECURRENCE("recurrence", "Recurrence"),

  @JsonProperty("relapse")
  RELAPSE("relapse", "Relapse"),

  @JsonProperty("inactive")
  INACTIVE("inactive", "Inactive"),

  @JsonProperty("remission")
  REMISSION("remission", "Remission"),

  @JsonProperty("resolved")
  RESOLVED("resolved", "Resolved"),

  @JsonProperty("unknown")
  UNKNOWN("unknown", "Unknown");

  /** FHIR code system for clinical status codes, as stored on ingested terminology codes. */
  public static final String CODE_SYSTEM =
      "http://terminology.hl7.org/CodeSystem/condition-clinical";

  private final String value;
  private final String display;

  public String getValue() {
    return value;
  }

  public String getDisplay() {
    return display;
  }

  public static ClinicalStatus fromValue(String value) {
    for (ClinicalStatus status : ClinicalStatus.values()) {
      if (status.getValue().equalsIgnoreCase(value)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown clinical status value: " + value);
  }

  public static ClinicalStatus fromDisplay(String display) {
    for (ClinicalStatus status : ClinicalStatus.values()) {
      if (status.getDisplay().equalsIgnoreCase(display)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown clinical status display: " + display);
  }
}
