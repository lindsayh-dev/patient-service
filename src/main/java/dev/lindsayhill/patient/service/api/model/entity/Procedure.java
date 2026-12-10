package dev.lindsayhill.patient.service.api.model.entity;

import dev.lindsayhill.patient.service.api.model.enums.ProcedureStatus;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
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
@Table(
    name = "procedure",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_procedure_patient_pk_procedure_id",
            columnNames = {"patient_pk", "procedure_id"}))
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class Procedure extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @ManyToOne
  @JoinColumn(name = "patient_pk", columnDefinition = "bigint", nullable = false)
  private Patient patient;

  @ManyToOne
  @JoinColumn(name = "performer_pk", columnDefinition = "bigint")
  private CareParty performer;

  @OneToMany(mappedBy = "procedure", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private Set<ProcedureCode> codes = new HashSet<>();

  @Column(name = "procedure_id", nullable = false, columnDefinition = "text")
  private String procedureId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, columnDefinition = "text")
  private ProcedureStatus status;

  @Column(name = "recorded_text", columnDefinition = "text")
  private String recordedText;

  @Column(name = "performed_date_time", columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime performedDateTime;

  @Column(name = "performed_period_start", columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime performedPeriodStart;

  @Column(name = "performed_period_end", columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime performedPeriodEnd;

  public void addCode(TerminologyCode terminologyCode) {
    codes.add(ProcedureCode.builder().procedure(this).terminologyCode(terminologyCode).build());
  }

  public Set<TerminologyCode> getTerminologyCodes() {
    return codes.stream().map(ProcedureCode::getTerminologyCode).collect(Collectors.toSet());
  }
}
