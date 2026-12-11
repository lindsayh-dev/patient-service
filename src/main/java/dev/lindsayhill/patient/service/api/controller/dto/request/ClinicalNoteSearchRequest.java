package dev.lindsayhill.patient.service.api.controller.dto.request;

import dev.lindsayhill.patient.service.api.controller.enums.ClinicalNoteSort;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalNoteStatus;
import jakarta.validation.constraints.NotNull;
import java.time.ZonedDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class ClinicalNoteSearchRequest extends PageRequest<ClinicalNoteSort> {

  private String searchText;

  @NotNull private Long patientPk;

  private List<ClinicalNoteStatus> statuses;
  private ZonedDateTime noteDateFrom;
  private ZonedDateTime noteDateTo;
}
