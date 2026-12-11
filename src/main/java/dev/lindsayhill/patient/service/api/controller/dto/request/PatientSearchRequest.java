package dev.lindsayhill.patient.service.api.controller.dto.request;

import dev.lindsayhill.patient.service.api.controller.enums.PatientSort;
import dev.lindsayhill.patient.service.api.model.enums.Gender;
import java.time.ZonedDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class PatientSearchRequest extends PageRequest<PatientSort> {

  private String searchText;
  private List<Gender> genders;
  private ZonedDateTime dateOfBirthFrom;
  private ZonedDateTime dateOfBirthTo;
  private Boolean isActive;
}
