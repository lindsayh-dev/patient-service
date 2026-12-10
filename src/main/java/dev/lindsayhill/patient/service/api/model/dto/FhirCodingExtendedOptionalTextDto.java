package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto.FhirCodingDisplayDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.Set;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Like {@link FhirCodingExtendedDto}, but {@code text} is optional. */
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class FhirCodingExtendedOptionalTextDto {

  @NotEmpty(message = "coding cannot be empty") private Set<@Valid FhirCodingDisplayDto> coding;

  private String text;
}
