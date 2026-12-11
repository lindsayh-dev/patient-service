package dev.lindsayhill.patient.service.api.model.entity.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.lindsayhill.patient.service.api.model.enums.PeriodUnitType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One FHIR dosage instruction, stored in {@code medication_request.dosage_instructions} (JSONB).
 * These classes have equals/hashCode so Hibernate dirty-checks the column by value; without them an
 * unchanged list rewrites the row on every flush.
 */
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@EqualsAndHashCode
@JsonIgnoreProperties(ignoreUnknown = true)
public class MedicalRequestDosageInstruction {

  private String text;
  private @Valid MedicationRequestTiming timing;

  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @Getter
  @Setter
  @EqualsAndHashCode
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class MedicationRequestTiming {
    private @Valid MedicationRequestTimingRepeat repeat;
  }

  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @Getter
  @Setter
  @EqualsAndHashCode
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class MedicationRequestTimingRepeat {
    @Positive(message = "frequency must be positive") private Integer frequency;

    @Positive(message = "period must be positive") private BigDecimal period;

    private PeriodUnitType periodUnit;
  }
}
