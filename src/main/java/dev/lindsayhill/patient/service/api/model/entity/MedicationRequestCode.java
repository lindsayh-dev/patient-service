package dev.lindsayhill.patient.service.api.model.entity;

import jakarta.persistence.Entity;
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
    name = "medication_request_code",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_medication_request_code",
            columnNames = {"medication_request_pk", "terminology_code_pk"}))
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class MedicationRequestCode extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @ManyToOne
  @JoinColumn(name = "medication_request_pk", columnDefinition = "bigint")
  private MedicationRequest medicationRequest;

  @ManyToOne
  @JoinColumn(name = "terminology_code_pk", columnDefinition = "bigint")
  private TerminologyCode terminologyCode;
}
