package dev.lindsayhill.patient.service.api.controller.dto.request;

import dev.lindsayhill.patient.service.api.controller.enums.ConditionSort;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalStatus;
import dev.lindsayhill.patient.service.api.model.enums.VerificationStatus;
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
public class ConditionSearchRequest extends PageRequest<ConditionSort> {

  private String searchText;

  @NotNull private Long patientPk;

  private ZonedDateTime onsetDateTimeFrom;
  private ZonedDateTime onsetDateTimeTo;
  private ZonedDateTime abatementDateTimeFrom;
  private ZonedDateTime abatementDateTimeTo;
  private List<ClinicalStatus> clinicalStatuses;
  private List<VerificationStatus> verificationStatuses;
}
