package dev.lindsayhill.patient.service.api.controller.dto;

import dev.lindsayhill.patient.service.api.model.enums.PatientNameType;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PatientNameDto {

  private Long pk;
  private PatientNameType nameType;
  private String firstName;
  private String familyName;
  private String givenName;
}
