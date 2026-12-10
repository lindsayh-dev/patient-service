package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalNoteStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.ZonedDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class FhirClinicalNoteDto {

  @NotBlank(message = "clinical note id cannot be blank") private String id;

  @NotNull(message = "status cannot be null") private ClinicalNoteStatus status;

  @NotNull(message = "subject cannot be null") private @Valid FhirReferenceDto subject;

  private @Valid FhirReferenceDto author;

  @NotNull(message = "date cannot be null") private ZonedDateTime date;

  @NotBlank(message = "content cannot be blank") private String content;
}
