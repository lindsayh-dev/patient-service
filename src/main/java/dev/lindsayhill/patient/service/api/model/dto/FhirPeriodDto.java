package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.AssertTrue;
import java.time.ZonedDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** A FHIR Period, with {@code start} and {@code end} parsed to UTC {@link ZonedDateTime}s. */
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
public class FhirPeriodDto {

  private ZonedDateTime start;

  private ZonedDateTime end;

  @JsonIgnore
  @AssertTrue(message = "end must not be before start") public boolean isEndNotBeforeStart() {
    return start == null || end == null || !end.isBefore(start);
  }
}
