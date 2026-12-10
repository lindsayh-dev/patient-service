package dev.lindsayhill.patient.service.api.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SoftDelete;
import org.hibernate.annotations.SoftDeleteType;

/**
 * A FHIR Binary resource. It is not linked to a patient. A document reference content points to it
 * by {@code binaryId}, see {@link DocumentReferenceContent#getBinaryId()}.
 */
@Entity
@Getter
@Setter
@Table(
    name = "binary_resource",
    uniqueConstraints =
        @UniqueConstraint(name = "uq_binary_resource_binary_id", columnNames = "binary_id"))
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class BinaryResource extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @Column(name = "binary_id", nullable = false, columnDefinition = "text")
  private String binaryId;

  @Column(name = "content_type", nullable = false, columnDefinition = "text")
  private String contentType;

  /** The decoded content. */
  @Column(name = "data", nullable = false, columnDefinition = "bytea")
  private byte[] data;
}
