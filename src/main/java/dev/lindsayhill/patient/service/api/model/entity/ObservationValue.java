package dev.lindsayhill.patient.service.api.model.entity;

import dev.lindsayhill.patient.service.api.model.enums.ObservationValueType;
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
import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.HashSet;
import java.util.Map;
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

/**
 * One {@code value[x]} of an observation. The observation's own value has no codes; a component's
 * value has the component's codes.
 */
@Entity
@Getter
@Setter
@Table(name = "observation_value")
@SuperBuilder
@NoArgsConstructor
@SoftDelete(strategy = SoftDeleteType.TIMESTAMP, columnName = "deleted_date")
public class ObservationValue extends BaseEntity {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long pk;

  @ManyToOne
  @JoinColumn(name = "observation_pk", columnDefinition = "bigint", nullable = false)
  private Observation observation;

  @OneToMany(mappedBy = "observationValue", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private Set<ObservationValueCode> codes = new HashSet<>();

  @Column(name = "numeric_value", columnDefinition = "numeric")
  private BigDecimal numericValue;

  @Column(name = "string_value", columnDefinition = "text")
  private String stringValue;

  @Column(name = "boolean_value", columnDefinition = "boolean")
  private Boolean booleanValue;

  @Column(name = "date_value", columnDefinition = "TIMESTAMP WITH TIME ZONE")
  private ZonedDateTime dateValue;

  @JdbcTypeCode(SqlTypes.JSON)
  @Column(name = "raw_value", nullable = false, columnDefinition = "jsonb")
  private Map<String, Object> rawValue;

  @Enumerated(EnumType.STRING)
  @Column(name = "value_type", nullable = false, columnDefinition = "text")
  private ObservationValueType valueType;

  @Column(name = "value_unit", columnDefinition = "text")
  private String valueUnit;

  @Column(name = "value_system", columnDefinition = "text")
  private String valueSystem;

  @Column(name = "value_code", columnDefinition = "text")
  private String valueCode;

  public void addCode(TerminologyCode terminologyCode) {
    codes.add(
        ObservationValueCode.builder()
            .observationValue(this)
            .terminologyCode(terminologyCode)
            .build());
  }

  public Set<TerminologyCode> getTerminologyCodes() {
    return codes.stream().map(ObservationValueCode::getTerminologyCode).collect(Collectors.toSet());
  }

  /** Copies the value columns (not the observation or codes) from another value. */
  public void copyValueFrom(ObservationValue other) {
    numericValue = other.numericValue;
    stringValue = other.stringValue;
    booleanValue = other.booleanValue;
    dateValue = other.dateValue;
    rawValue = other.rawValue;
    valueType = other.valueType;
    valueUnit = other.valueUnit;
    valueSystem = other.valueSystem;
    valueCode = other.valueCode;
  }
}
