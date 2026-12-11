package dev.lindsayhill.patient.service.api.controller.dto.request;

import dev.lindsayhill.patient.service.api.controller.enums.DocumentReferenceSort;
import dev.lindsayhill.patient.service.api.model.enums.DocumentReferenceStatus;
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
public class DocumentReferenceSearchRequest extends PageRequest<DocumentReferenceSort> {

  private String searchText;

  @NotNull private Long patientPk;

  private List<DocumentReferenceStatus> statuses;
  private ZonedDateTime documentDateFrom;
  private ZonedDateTime documentDateTo;
}
