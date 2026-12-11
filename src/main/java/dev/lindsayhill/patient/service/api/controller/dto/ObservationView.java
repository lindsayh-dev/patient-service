package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.SubqueryInitiator;
import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import com.blazebit.persistence.view.Mapping;
import com.blazebit.persistence.view.MappingSubquery;
import com.blazebit.persistence.view.SubqueryProvider;
import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.lindsayhill.patient.service.api.model.entity.Observation;
import dev.lindsayhill.patient.service.api.model.entity.ObservationCode;
import dev.lindsayhill.patient.service.api.model.enums.ObservationStatus;
import java.time.ZonedDateTime;
import java.util.Set;

/** Observation with its own value and component values. */
@EntityView(Observation.class)
public interface ObservationView {

  @IdMapping
  Long getPk();

  String getObservationId();

  ObservationStatus getStatus();

  /** Alphabetically-first code display, one value per observation. */
  @MappingSubquery(CodeDisplaySubqueryProvider.class)
  String getCodeDisplay();

  String getRecordedText();

  ZonedDateTime getEffectiveDateTime();

  @Mapping("performer.display")
  String getPerformerDisplay();

  Set<ObservationValueView> getValues();

  /**
   * Lowercased alphabetically-first code display, so search results can be sorted on it
   * case-insensitively. Not part of the response.
   */
  @JsonIgnore
  @MappingSubquery(SortCodeDisplaySubqueryProvider.class)
  String getSortCodeDisplay();

  class CodeDisplaySubqueryProvider implements SubqueryProvider {
    @Override
    public <T> T createSubquery(SubqueryInitiator<T> initiator) {
      return initiator
          .from(ObservationCode.class, "displayCode")
          .select("MIN(displayCode.terminologyCode.display)")
          .where("displayCode.observation.pk")
          .eqExpression("OUTER(pk)")
          .end();
    }
  }

  class SortCodeDisplaySubqueryProvider implements SubqueryProvider {
    @Override
    public <T> T createSubquery(SubqueryInitiator<T> initiator) {
      return initiator
          .from(ObservationCode.class, "sortCode")
          .select("MIN(LOWER(sortCode.terminologyCode.display))")
          .where("sortCode.observation.pk")
          .eqExpression("OUTER(pk)")
          .end();
    }
  }
}
