package dev.lindsayhill.patient.service.api.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;

/**
 * The bytes of a document reference attachment. Either a FHIR Binary resource, which is loaded
 * without a document reference and linked when a document reference's attachment url points to it,
 * or an attachment's inline data, which has no {@code binaryId}. A Binary no document reference
 * points to stays unlinked.
 */
@Entity
@Getter
@Setter
@Table(name = "binary_resource")
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class BinaryResource extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  /** The FHIR Binary id, or {@code null} for inline attachment data. */
  @Column(name = "binary_id", columnDefinition = "text")
  private String binaryId;

  @ManyToOne
  @JoinColumn(name = "document_reference_pk", columnDefinition = "bigint")
  private DocumentReference documentReference;

  @Column(name = "content_type", nullable = false, columnDefinition = "text")
  private String contentType;

  /** The decoded content. */
  @Column(name = "data", nullable = false, columnDefinition = "bytea")
  private byte[] data;
}
