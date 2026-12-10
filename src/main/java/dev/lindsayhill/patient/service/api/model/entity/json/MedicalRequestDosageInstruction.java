package dev.lindsayhill.patient.service.api.model.entity.json;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class MedicalRequestDosageInstruction {

  private String text;
  private @Valid MedicationRequestTiming timing;

  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @Getter
  @Setter
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class MedicationRequestTiming {
    private @Valid MedicationRequestTimingRepeat repeat;
  }

  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @Getter
  @Setter
  @JsonIgnoreProperties(ignoreUnknown = true)
  public static class MedicationRequestTimingRepeat {
    @Positive(message = "frequency must be positive") private Integer frequency;

    @Positive(message = "period must be positive") private BigDecimal period;

    private String periodUnit;
  }
}
