package dev.lindsayhill.patient.service.api.controller.dto.request;

import dev.lindsayhill.patient.service.api.controller.enums.MedicationRequestSort;
import dev.lindsayhill.patient.service.api.model.enums.MedicationRequestStatus;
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
public class MedicationRequestSearchRequest extends PageRequest<MedicationRequestSort> {

  private String searchText;

  @NotNull private Long patientPk;

  private List<MedicationRequestStatus> statuses;
  private ZonedDateTime authoredOnFrom;
  private ZonedDateTime authoredOnTo;
}
