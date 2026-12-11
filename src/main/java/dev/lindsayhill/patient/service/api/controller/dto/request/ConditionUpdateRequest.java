package dev.lindsayhill.patient.service.api.controller.dto.request;

import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalStatus;
import dev.lindsayhill.patient.service.api.model.enums.VerificationStatus;
import jakarta.validation.constraints.AssertTrue;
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

  /** New clinical status, or {@code null} to leave it unchanged. */
  private ClinicalStatus clinicalStatus;

  /** New verification status, or {@code null} to leave it unchanged. */
  private VerificationStatus verificationStatus;

  @JsonIgnore
  @AssertTrue(message = "At least one of clinicalStatus or verificationStatus is required") public boolean isAnyStatusPresent() {
    return clinicalStatus != null || verificationStatus != null;
  }
}
