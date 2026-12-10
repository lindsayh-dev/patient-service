package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.lindsayhill.patient.service.api.model.enums.ProcedureStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.ZonedDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class FhirProcedureDto {

  @NotBlank(message = "procedure id cannot be blank") private String id;

  @NotNull(message = "status cannot be null") private ProcedureStatus status;

  @NotNull(message = "code cannot be null") private @Valid FhirCodingExtendedOptionalTextDto code;

  @NotNull(message = "subject cannot be null") private @Valid FhirReferenceDto subject;

  private ZonedDateTime performedDateTime;

  private @Valid FhirPeriodDto performedPeriod;

  private List<@Valid FhirProcedurePerformerDto> performer;

  @JsonIgnore
  @AssertTrue(message = "only one of performedDateTime or performedPeriod is allowed") public boolean isAtMostOnePerformed() {
    return performedDateTime == null || performedPeriod == null;
  }

  /** A performer of the procedure. Only the {@code actor} reference is kept. */
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  @Data
  public static class FhirProcedurePerformerDto {

    @NotNull(message = "performer actor cannot be null") private @Valid FhirReferenceDto actor;
  }
}
