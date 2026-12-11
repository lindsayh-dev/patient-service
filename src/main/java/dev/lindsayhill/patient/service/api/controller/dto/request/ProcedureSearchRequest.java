package dev.lindsayhill.patient.service.api.controller.dto.request;

import dev.lindsayhill.patient.service.api.controller.enums.ProcedureSort;
import jakarta.validation.constraints.NotNull;
import java.time.ZonedDateTime;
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
public class ProcedureSearchRequest extends PageRequest<ProcedureSort> {

  private String searchText;

  @NotNull private Long patientPk;

  private ZonedDateTime performedDateTimeFrom;
  private ZonedDateTime performedDateTimeTo;
}
