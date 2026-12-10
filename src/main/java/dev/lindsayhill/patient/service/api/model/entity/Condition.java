package dev.lindsayhill.patient.service.api.model.entity;

import dev.lindsayhill.patient.service.api.model.enums.ConditionCodeType;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;

@Entity
@Getter
@Setter
@Table(name = "condition")
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class Condition extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @ManyToOne
  @JoinColumn(name = "patient_pk", columnDefinition = "bigint", nullable = false)
  private Patient patient;

  @ManyToOne
  @JoinColumn(name = "recorder_pk", columnDefinition = "bigint", nullable = false)
  private CareParty recorder;

  @OneToMany(mappedBy = "condition", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private Set<ConditionCode> codes = new HashSet<>();

  @Column(name = "condition_id")
  private String conditionId;

  @Column(name = "onset_date_time", columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime onsetDateTime;

  @Column(name = "abatement_date_time", columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime abatementDateTime;

  @Column(name = "recorded_text", columnDefinition = "text")
  private String recordedText;

  public void addCode(TerminologyCode terminologyCode, ConditionCodeType conditionCodeType) {
    codes.add(
        ConditionCode.builder()
            .condition(this)
            .terminologyCode(terminologyCode)
            .conditionCodeType(conditionCodeType)
            .build());
  }

  public Set<TerminologyCode> getTerminologyCodes(ConditionCodeType conditionCodeType) {
    return codes.stream()
        .filter(code -> code.getConditionCodeType() == conditionCodeType)
        .map(ConditionCode::getTerminologyCode)
        .collect(Collectors.toSet());
  }
}
