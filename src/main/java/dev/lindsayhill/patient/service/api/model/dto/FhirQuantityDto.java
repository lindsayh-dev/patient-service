package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** A FHIR Quantity, e.g. {@code {"value": 145, "unit": "mmHg", "system": "...", "code": "..."}}. */
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
public class FhirQuantityDto {

  @NotNull(message = "value cannot be null") private BigDecimal value;

  private String unit;

  private String system;

  private String code;
}
