package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * FHIR Procedure status codes, from value set {@code http://hl7.org/fhir/ValueSet/event-status}.
 * {@link #getValue()} returns the lowercase FHIR code.
 */
@Getter
@RequiredArgsConstructor
public enum ProcedureStatus {
  @JsonProperty("preparation")
  PREPARATION("preparation", "Preparation"),

  @JsonProperty("in-progress")
  IN_PROGRESS("in-progress", "In Progress"),

  @JsonProperty("not-done")
  NOT_DONE("not-done", "Not Done"),

  @JsonProperty("on-hold")
  ON_HOLD("on-hold", "On Hold"),

  @JsonProperty("stopped")
  STOPPED("stopped", "Stopped"),

  @JsonProperty("completed")
  COMPLETED("completed", "Completed"),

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

  public static ProcedureStatus fromValue(String value) {
    for (ProcedureStatus status : ProcedureStatus.values()) {
      if (status.getValue().equalsIgnoreCase(value)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown procedure status value: " + value);
  }

  public static ProcedureStatus fromDisplay(String display) {
    for (ProcedureStatus status : ProcedureStatus.values()) {
      if (status.getDisplay().equalsIgnoreCase(display)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown procedure status display: " + display);
  }
}
