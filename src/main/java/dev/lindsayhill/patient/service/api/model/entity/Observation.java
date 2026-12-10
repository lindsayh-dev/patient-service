package dev.lindsayhill.patient.service.api.model.entity;

import dev.lindsayhill.patient.service.api.model.enums.ObservationStatus;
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
    name = "observation",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_observation_patient_pk_observation_id",
            columnNames = {"patient_pk", "observation_id"}))
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class Observation extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @ManyToOne
  @JoinColumn(name = "patient_pk", columnDefinition = "bigint", nullable = false)
  private Patient patient;

  @ManyToOne
  @JoinColumn(name = "performer_pk", columnDefinition = "bigint")
  private CareParty performer;

  @OneToMany(mappedBy = "observation", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private Set<ObservationCode> codes = new HashSet<>();

  /** The observation's own value (no codes) and its component values (with codes). */
  @OneToMany(mappedBy = "observation", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private Set<ObservationValue> values = new HashSet<>();

  @Column(name = "observation_id", nullable = false, columnDefinition = "text")
  private String observationId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, columnDefinition = "text")
  private ObservationStatus status;

  @Column(name = "recorded_text", columnDefinition = "text")
  private String recordedText;

  @Column(name = "effective_date_time", columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime effectiveDateTime;

  public void addCode(TerminologyCode terminologyCode) {
    codes.add(ObservationCode.builder().observation(this).terminologyCode(terminologyCode).build());
  }

  public Set<TerminologyCode> getTerminologyCodes() {
    return codes.stream().map(ObservationCode::getTerminologyCode).collect(Collectors.toSet());
  }

  public void addValue(ObservationValue value) {
    value.setObservation(this);
    values.add(value);
  }
}
