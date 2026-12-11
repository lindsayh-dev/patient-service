package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import dev.lindsayhill.patient.service.api.model.enums.Gender;
import dev.lindsayhill.patient.service.api.model.enums.PatientNameType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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
public class FhirPatientDto {

  @NotBlank(message = "Patient id cannot be blank") private String id;

  @JsonProperty("name")
  private List<@Valid FhirPatientName> fhirPatientNames;

  private Gender gender;
  private ZonedDateTime birthDate;

  @JsonProperty("active")
  private Boolean isActive;

  @Builder
  @Data
  @AllArgsConstructor
  @NoArgsConstructor
  public static class FhirPatientName {

    @JsonProperty("use")
    private PatientNameType nameType;

    @JsonProperty("family")
    private String familyName;

    @JsonProperty("given")
    private List<String> givenNames;
  }
}
