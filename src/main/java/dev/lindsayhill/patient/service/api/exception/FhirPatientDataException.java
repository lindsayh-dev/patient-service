package dev.lindsayhill.patient.service.api.exception;

import java.time.format.DateTimeParseException;

public class FhirPatientDataException extends RuntimeException {
  public FhirPatientDataException(String message, DateTimeParseException ex) {
    super(message, ex);
  }
}
