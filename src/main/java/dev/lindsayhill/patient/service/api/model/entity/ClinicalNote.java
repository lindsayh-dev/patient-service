package dev.lindsayhill.patient.service.api.model.entity;

import dev.lindsayhill.patient.service.api.model.enums.ClinicalNoteStatus;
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
import java.time.ZonedDateTime;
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
    name = "clinical_note",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_clinical_note_patient_pk_clinical_note_id",
            columnNames = {"patient_pk", "clinical_note_id"}))
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class ClinicalNote extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @ManyToOne
  @JoinColumn(name = "patient_pk", columnDefinition = "bigint", nullable = false)
  private Patient patient;

  @ManyToOne
  @JoinColumn(name = "author_pk", columnDefinition = "bigint")
  private CareParty author;

  @Column(name = "clinical_note_id", nullable = false, columnDefinition = "text")
  private String clinicalNoteId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, columnDefinition = "text")
  private ClinicalNoteStatus status;

  @Column(name = "note_date", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime noteDate;

  @Column(name = "content", nullable = false, columnDefinition = "text")
  private String content;
}
