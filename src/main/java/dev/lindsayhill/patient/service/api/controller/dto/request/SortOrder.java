package dev.lindsayhill.patient.service.api.controller.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SortOrder<E extends Enum<E>> {

  @NotNull(message = "Sort field cannot be null") private E field;

  @Builder.Default private SortOrderDirection direction = SortOrderDirection.ASC;

  @Builder.Default private NullHandling nullHandling = NullHandling.NULLS_LAST;

  public enum NullHandling {
    NULLS_FIRST,
    NULLS_LAST
  }

  public enum SortOrderDirection {
    ASC,
    DESC
  }
}
