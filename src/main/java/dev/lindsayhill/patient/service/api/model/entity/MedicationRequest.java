package dev.lindsayhill.patient.service.api.model.entity;

import dev.lindsayhill.patient.service.api.model.entity.json.MedicalRequestDosageInstruction;
import dev.lindsayhill.patient.service.api.model.enums.MedicationRequestStatus;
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
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;
import org.hibernate.type.SqlTypes;

@Entity
@Getter
@Setter
@Table(
    name = "medication_request",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_medication_request_patient_pk_medication_request_id",
            columnNames = {"patient_pk", "medication_request_id"}))
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class MedicationRequest extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @ManyToOne
  @JoinColumn(name = "patient_pk", columnDefinition = "bigint", nullable = false)
  private Patient patient;

  @ManyToOne
  @JoinColumn(name = "requester_pk", columnDefinition = "bigint")
  private CareParty requester;

  @OneToMany(mappedBy = "medicationRequest", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private Set<MedicationRequestCode> codes = new HashSet<>();

  @Column(name = "medication_request_id", nullable = false, columnDefinition = "text")
  private String medicationRequestId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, columnDefinition = "text")
  private MedicationRequestStatus status;

  @Column(name = "intent", nullable = false, columnDefinition = "text")
  private String intent;

  @Column(name = "recorded_text", columnDefinition = "text")
  private String recordedText;

  @Column(name = "authored_on", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime authoredOn;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "dosage_instructions", columnDefinition = "jsonb")
  private List<MedicalRequestDosageInstruction> dosageInstructions;

  public void addCode(TerminologyCode terminologyCode) {
    codes.add(
        MedicationRequestCode.builder()
            .medicationRequest(this)
            .terminologyCode(terminologyCode)
            .build());
  }

  public Set<TerminologyCode> getTerminologyCodes() {
    return codes.stream()
        .map(MedicationRequestCode::getTerminologyCode)
        .collect(Collectors.toSet());
  }
}
