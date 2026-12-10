package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * ClinicalNote status codes, using the FHIR Composition status codes from value set {@code
 * http://hl7.org/fhir/ValueSet/composition-status}. {@link #getValue()} returns the lowercase code.
 */
@Getter
@RequiredArgsConstructor
public enum ClinicalNoteStatus {
  @JsonProperty("preliminary")
  PRELIMINARY("preliminary", "Preliminary"),

  @JsonProperty("final")
  FINAL("final", "Final"),

  @JsonProperty("amended")
  AMENDED("amended", "Amended"),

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

  public static ClinicalNoteStatus fromValue(String value) {
    for (ClinicalNoteStatus status : ClinicalNoteStatus.values()) {
      if (status.getValue().equalsIgnoreCase(value)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown clinical note status value: " + value);
  }

  public static ClinicalNoteStatus fromDisplay(String display) {
    for (ClinicalNoteStatus status : ClinicalNoteStatus.values()) {
      if (status.getDisplay().equalsIgnoreCase(display)) {
        return status;
      }
    }
    throw new IllegalArgumentException("Unknown clinical note status display: " + display);
  }
}
