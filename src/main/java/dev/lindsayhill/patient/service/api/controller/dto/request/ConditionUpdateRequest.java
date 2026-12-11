package dev.lindsayhill.patient.service.api.controller.dto.request;

import dev.lindsayhill.patient.service.api.model.enums.ClinicalStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConditionUpdateRequest {

  @NotNull private Long patientPk;

  /** New clinical status. */
  @NotNull(message = "clinicalStatus is required") private ClinicalStatus clinicalStatus;
}
