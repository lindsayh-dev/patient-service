package dev.lindsayhill.patient.service.api.controller.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

@Data
@AllArgsConstructor
@NoArgsConstructor
@SuperBuilder
public abstract class PageRequest<E extends Enum<E>> {

  @Min(value = 1, message = "Page number must be greater than or equal to 1") @Builder.Default
  private int page = 1;

  @Min(value = 1, message = "Page size must be greater than 0") @Builder.Default
  private int pageSize = 10;

  private List<@Valid SortOrder<E>> sortOrders;
}
