package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * FHIR Condition verification status codes, from code system {@code
 * http://terminology.hl7.org/CodeSystem/condition-ver-status}. {@link #getValue()} returns the
 * lowercase FHIR code.
 */
@Getter
@RequiredArgsConstructor
public enum VerificationStatus {
  @JsonProperty("unconfirmed")
  UNCONFIRMED("unconfirmed", "Unconfirmed"),

  @JsonProperty("provisional")
  PROVISIONAL("provisional", "Provisional"),

  @JsonProperty("differential")
  DIFFERENTIAL("differential", "Differential"),

  @JsonProperty("confirmed")
  CONFIRMED("confirmed", "Confirmed"),

  @JsonProperty("refuted")
  REFUTED("refuted", "Refuted"),

  @JsonProperty("entered-in-error")
  ENTERED_IN_ERROR("entered-in-error", "Entered in Error");

  /** FHIR code system for verification status codes, as stored on ingested terminology codes. */
  public static final String CODE_SYSTEM =
      "http://terminology.hl7.org/CodeSystem/condition-ver-status";

  private final String value;
  private final String display;

  public String getValue() {
    return value;
  }

  public String getDisplay() {
    return display;
  }

  public static VerificationStatus fromValue(String value) {
    for (VerificationStatus status : VerificationStatus.values()) {
      if (status.getValue().equalsIgnoreCase(value)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown verification status value: " + value);
  }

  public static VerificationStatus fromDisplay(String display) {
    for (VerificationStatus status : VerificationStatus.values()) {
      if (status.getDisplay().equalsIgnoreCase(display)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown verification status display: " + display);
  }
}
