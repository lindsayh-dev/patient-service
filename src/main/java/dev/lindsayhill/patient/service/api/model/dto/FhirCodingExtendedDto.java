package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
public class FhirCodingExtendedDto {

  @NotEmpty(message = "coding cannot be empty") private Set<@Valid FhirCodingDisplayDto> coding;

  @NotBlank(message = "text cannot be blank") private String text;

  @Builder
  @Data
  @AllArgsConstructor
  @NoArgsConstructor
  public static class FhirCodingDisplayDto {

    @NotBlank(message = "system cannot be blank") private String system;

    @NotBlank(message = "code cannot be blank") private String code;

    @NotBlank(message = "display cannot be blank") private String display;
  }
}
