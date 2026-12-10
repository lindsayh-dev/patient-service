package dev.lindsayhill.patient.service.api.model.entity;

import dev.lindsayhill.patient.service.api.model.enums.ConditionCodeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;

@Entity
@Getter
@Setter
@Table(
    name = "condition_code",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_condition_code",
            columnNames = {"condition_pk", "terminology_code_pk"}))
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class ConditionCode extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @ManyToOne
  @JoinColumn(name = "condition_pk", columnDefinition = "bigint")
  private Condition condition;

  @ManyToOne
  @JoinColumn(name = "terminology_code_pk", columnDefinition = "bigint")
  private TerminologyCode terminologyCode;

  @Enumerated(EnumType.STRING)
  @Column(name = "condition_code_type", nullable = false, columnDefinition = "text")
  private ConditionCodeType conditionCodeType;
}
