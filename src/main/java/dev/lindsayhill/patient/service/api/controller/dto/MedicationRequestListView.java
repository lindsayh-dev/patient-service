package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.SubqueryInitiator;
import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import com.blazebit.persistence.view.Mapping;
import com.blazebit.persistence.view.MappingSubquery;
import com.blazebit.persistence.view.SubqueryProvider;
import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.lindsayhill.patient.service.api.model.entity.MedicationRequest;
import dev.lindsayhill.patient.service.api.model.entity.MedicationRequestCode;
import dev.lindsayhill.patient.service.api.model.enums.MedicationRequestStatus;
import java.time.ZonedDateTime;

/** Medication request as returned in search results. */
@EntityView(MedicationRequest.class)
public interface MedicationRequestListView {

  @IdMapping
  Long getPk();

  String getMedicationRequestId();

  MedicationRequestStatus getStatus();

  String getIntent();

  /** Alphabetically-first medication coding display, one value per medication request. */
  @MappingSubquery(MedicationDisplaySubqueryProvider.class)
  String getMedicationDisplay();

  String getRecordedText();

  @Mapping("requester.display")
  String getRequesterDisplay();

  ZonedDateTime getAuthoredOn();

  /**
   * Lowercased alphabetically-first medication coding display, so search results can be sorted on
   * it case-insensitively. Not part of the response.
   */
  @JsonIgnore
  @MappingSubquery(SortMedicationDisplaySubqueryProvider.class)
  String getSortMedicationDisplay();

  class MedicationDisplaySubqueryProvider implements SubqueryProvider {
    @Override
    public <T> T createSubquery(SubqueryInitiator<T> initiator) {
      return initiator
          .from(MedicationRequestCode.class, "displayCode")
          .select("MIN(displayCode.terminologyCode.display)")
          .where("displayCode.medicationRequest.pk")
          .eqExpression("OUTER(pk)")
          .end();
    }
  }

  class SortMedicationDisplaySubqueryProvider implements SubqueryProvider {
    @Override
    public <T> T createSubquery(SubqueryInitiator<T> initiator) {
      return initiator
          .from(MedicationRequestCode.class, "sortCode")
          .select("MIN(LOWER(sortCode.terminologyCode.display))")
          .where("sortCode.medicationRequest.pk")
          .eqExpression("OUTER(pk)")
          .end();
    }
  }
}
