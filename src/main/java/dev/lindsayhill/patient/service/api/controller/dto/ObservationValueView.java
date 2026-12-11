package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import com.blazebit.persistence.view.Mapping;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import dev.lindsayhill.patient.service.api.model.entity.ObservationValue;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Objects;
import java.util.Set;

/**
 * One value of an observation. {@link #getValue()} is a string, number or boolean; value types
 * stored in none of those columns (e.g. date-time, ratio, period) have a {@code null} value.
 */
@EntityView(ObservationValue.class)
@JsonPropertyOrder({"componentName", "value", "unit"})
public interface ObservationValueView {

  @JsonIgnore
  @IdMapping
  Long getPk();

  // A correlated MIN subquery here is not tied to each value row inside the collection, so the
  // displays are mapped and the first is picked in getComponentName()
  @JsonIgnore
  @Mapping("codes.terminologyCode.display")
  Set<String> getCodeDisplays();

  @JsonIgnore
  BigDecimal getNumericValue();

  @JsonIgnore
  String getStringValue();

  @JsonIgnore
  Boolean getBooleanValue();

  @Mapping("valueUnit")
  String getUnit();

  /**
   * Alphabetically-first code display of the component, or {@code null} for the observation's own
   * value, which has no codes.
   */
  default String getComponentName() {
    return getCodeDisplays().stream()
        .filter(Objects::nonNull)
        .min(Comparator.naturalOrder())
        .orElse(null);
  }

  /** The boolean, numeric or string value, whichever is set. */
  default Object getValue() {
    if (getBooleanValue() != null) {
      return getBooleanValue();
    }
    if (getNumericValue() != null) {
      return getNumericValue();
    }
    return getStringValue();
  }
}
