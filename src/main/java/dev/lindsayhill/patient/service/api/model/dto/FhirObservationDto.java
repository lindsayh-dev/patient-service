package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.lindsayhill.patient.service.api.model.enums.ObservationStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.ZonedDateTime;
import java.util.List;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;

@SuperBuilder
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
public class FhirObservationDto extends FhirObservationValueDto {

  @NotBlank(message = "observation id cannot be blank") private String id;

  @NotNull(message = "status cannot be null") private ObservationStatus status;

  @NotNull(message = "code cannot be null") private @Valid FhirCodingExtendedOptionalTextDto code;

  @NotNull(message = "subject cannot be null") private @Valid FhirReferenceDto subject;

  private ZonedDateTime effectiveDateTime;

  private List<@Valid FhirReferenceDto> performer;

  private List<@Valid FhirObservationComponentDto> component;

  @JsonIgnore
  @AssertTrue(message = "only one value[x] is allowed") public boolean isAtMostOneValue() {
    return getValueCount() <= 1;
  }

  /** A component, e.g. the systolic reading of a blood pressure panel. */
  @SuperBuilder
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  @Data
  @EqualsAndHashCode(callSuper = true)
  @ToString(callSuper = true)
  public static class FhirObservationComponentDto extends FhirObservationValueDto {

    @NotNull(message = "component code cannot be null") private @Valid FhirCodingExtendedOptionalTextDto code;

    @JsonIgnore
    @AssertTrue(message = "a component must have exactly one value[x]") public boolean isExactlyOneValue() {
      return getValueCount() == 1;
    }
  }
}
