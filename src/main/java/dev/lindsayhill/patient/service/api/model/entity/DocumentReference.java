package dev.lindsayhill.patient.service.api.model.entity;

import dev.lindsayhill.patient.service.api.model.enums.DocumentReferenceStatus;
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
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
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
    name = "document_reference",
    uniqueConstraints =
        @UniqueConstraint(
            name = "uq_document_reference_patient_pk_document_reference_id",
            columnNames = {"patient_pk", "document_reference_id"}))
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class DocumentReference extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @ManyToOne
  @JoinColumn(name = "patient_pk", columnDefinition = "bigint", nullable = false)
  private Patient patient;

  @ManyToOne
  @JoinColumn(name = "author_pk", columnDefinition = "bigint")
  private CareParty author;

  /** The document type codes. */
  @OneToMany(mappedBy = "documentReference", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private Set<DocumentReferenceCode> typeCodes = new HashSet<>();

  @OneToMany(mappedBy = "documentReference", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("pk")
  @Builder.Default
  private List<DocumentReferenceContent> contents = new ArrayList<>();

  @Column(name = "document_reference_id", nullable = false, columnDefinition = "text")
  private String documentReferenceId;

  @Enumerated(EnumType.STRING)
  @Column(name = "status", nullable = false, columnDefinition = "text")
  private DocumentReferenceStatus status;

  @Column(name = "recorded_text", columnDefinition = "text")
  private String recordedText;

  @Column(name = "document_date", nullable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime documentDate;

  public void addTypeCode(TerminologyCode terminologyCode) {
    typeCodes.add(
        DocumentReferenceCode.builder()
            .documentReference(this)
            .terminologyCode(terminologyCode)
            .build());
  }

  public Set<TerminologyCode> getTypeTerminologyCodes() {
    return typeCodes.stream()
        .map(DocumentReferenceCode::getTerminologyCode)
        .collect(Collectors.toSet());
  }

  public void addContent(DocumentReferenceContent content) {
    content.setDocumentReference(this);
    contents.add(content);
  }
}
