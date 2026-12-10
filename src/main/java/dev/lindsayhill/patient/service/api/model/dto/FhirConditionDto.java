package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalStatus;
import dev.lindsayhill.patient.service.api.model.enums.VerificationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.ZonedDateTime;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class FhirConditionDto {

  @NotBlank(message = "condition id cannot be blank") private String id;

  @NotNull(message = "clinical status cannot be null") private @Valid FhirClinicalStatusCoding clinicalStatus;

  @NotNull(message = "verification status cannot be null") private @Valid FhirVerificationStatusCoding verificationStatus;

  @NotNull(message = "code cannot be null") private @Valid FhirCodingExtendedDto code;

  @NotNull(message = "subject cannot be null") private @Valid FhirReferenceDto subject;

  @NotNull(message = "onset date time cannot be null") private ZonedDateTime onsetDateTime;

  private ZonedDateTime abatementDateTime;

  @NotNull(message = "recorder cannot be null") private @Valid FhirReferenceDto recorder;

  @Builder
  @Data
  @AllArgsConstructor
  @NoArgsConstructor
  public static class FhirClinicalStatusCoding {

    @NotEmpty(message = "coding cannot be empty") private Set<@Valid FhirClinicalStatusCodingDto> coding;
  }

  /** One clinical status coding; {@code code} is read into a {@link ClinicalStatus}. */
  @Builder
  @Data
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class FhirClinicalStatusCodingDto {

    @NotBlank(message = "system cannot be blank") private String system;

    @NotNull(message = "clinical status code cannot be null") private ClinicalStatus code;
  }

  @Builder
  @Data
  @AllArgsConstructor
  @NoArgsConstructor
  public static class FhirVerificationStatusCoding {

    @NotEmpty(message = "coding cannot be empty") private Set<@Valid FhirVerificationStatusCodingDto> coding;
  }

  /** One verification status coding; {@code code} is read into a {@link VerificationStatus}. */
  @Builder
  @Data
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class FhirVerificationStatusCodingDto {

    @NotBlank(message = "system cannot be blank") private String system;

    @NotNull(message = "verification status code cannot be null") private VerificationStatus code;
  }
}
