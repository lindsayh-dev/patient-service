package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.lindsayhill.patient.service.api.model.entity.json.MedicalRequestDosageInstruction;
import dev.lindsayhill.patient.service.api.model.enums.MedicationRequestStatus;
import jakarta.validation.Valid;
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
public class FhirMedicationRequestDto {

  @NotBlank(message = "medication request id cannot be blank") private String id;

  @NotNull(message = "status cannot be null") private MedicationRequestStatus status;

  @NotBlank(message = "intent cannot be blank") private String intent;

  @NotNull(message = "medication codeable concept cannot be null") private @Valid FhirCodingExtendedOptionalTextDto medicationCodeableConcept;

  @NotNull(message = "subject cannot be null") private @Valid FhirReferenceDto subject;

  @NotNull(message = "authored on cannot be null") private ZonedDateTime authoredOn;

  private @Valid FhirReferenceDto requester;

  private List<@Valid MedicalRequestDosageInstruction> dosageInstruction;
}
