package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * FHIR DocumentReference status codes, from value set {@code
 * http://hl7.org/fhir/ValueSet/document-reference-status}. {@link #getValue()} returns the
 * lowercase FHIR code.
 */
@Getter
@RequiredArgsConstructor
public enum DocumentReferenceStatus {
  @JsonProperty("current")
  CURRENT("current", "Current"),

  @JsonProperty("superseded")
  SUPERSEDED("superseded", "Superseded"),

  @JsonProperty("entered-in-error")
  ENTERED_IN_ERROR("entered-in-error", "Entered in Error");

  private final String value;
  private final String display;

  public String getValue() {
    return value;
  }

  public String getDisplay() {
    return display;
  }

  public static DocumentReferenceStatus fromValue(String value) {
    for (DocumentReferenceStatus status : DocumentReferenceStatus.values()) {
      if (status.getValue().equalsIgnoreCase(value)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown document reference status value: " + value);
  }

  public static DocumentReferenceStatus fromDisplay(String display) {
    for (DocumentReferenceStatus status : DocumentReferenceStatus.values()) {
      if (status.getDisplay().equalsIgnoreCase(display)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown document reference status display: " + display);
  }
}
