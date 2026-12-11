package dev.lindsayhill.patient.service.api.controller.dto.request;

import dev.lindsayhill.patient.service.api.controller.enums.ObservationSort;
import dev.lindsayhill.patient.service.api.model.enums.ObservationStatus;
import jakarta.validation.constraints.NotNull;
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
public class ObservationSearchRequest extends PageRequest<ObservationSort> {

  private String searchText;

  @NotNull private Long patientPk;

  private List<ObservationStatus> statuses;
  private ZonedDateTime effectiveDateTimeFrom;
  private ZonedDateTime effectiveDateTimeTo;
}
