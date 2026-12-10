package dev.lindsayhill.patient.service.api.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import java.time.ZonedDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SQLRestriction;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

@Getter
@Setter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@SuperBuilder
@NoArgsConstructor
@SQLRestriction("deleted_date IS NULL") // automatically appends this to all SELECT queries
public abstract class BaseEntity {

  @CreatedDate
  @Column(name = "created_date", updatable = false, columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime createdDate;

  @LastModifiedDate
  @Column(name = "updated_date", columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime updatedDate;

  @Column(
      name = "deleted_date",
      insertable = false,
      updatable = false,
      columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime deletedDate;
}
