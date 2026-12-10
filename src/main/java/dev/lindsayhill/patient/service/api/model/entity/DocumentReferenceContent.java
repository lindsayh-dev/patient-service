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

/** One attachment of a document reference: a link to a Binary, or inline data. */
@Entity
@Getter
@Setter
@Table(name = "document_reference_content")
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class DocumentReferenceContent extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @ManyToOne
  @JoinColumn(name = "document_reference_pk", columnDefinition = "bigint", nullable = false)
  private DocumentReference documentReference;

  @Column(name = "content_type", columnDefinition = "text")
  private String contentType;

  /** The attachment url as given, e.g. {@code Binary/binary-001}. */
  @Column(name = "url", columnDefinition = "text")
  private String url;

  /**
   * The id of the {@link BinaryResource} the url points to, or {@code null} if the url is not a
   * {@code Binary/<id>} reference. There is no foreign key, because a DocumentReference can be
   * loaded before its Binary. When reading, join on {@code binary_resource.binary_id} and skip the
   * content if no Binary matches.
   */
  @Column(name = "binary_id", columnDefinition = "text")
  private String binaryId;

  /** Inline content decoded from the attachment's base64 {@code data}. */
  @Column(name = "data", columnDefinition = "bytea")
  private byte[] data;
}
