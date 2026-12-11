package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.SubqueryInitiator;
import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import com.blazebit.persistence.view.Mapping;
import com.blazebit.persistence.view.MappingSubquery;
import com.blazebit.persistence.view.SubqueryProvider;
import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.lindsayhill.patient.service.api.model.entity.Condition;
import dev.lindsayhill.patient.service.api.model.entity.ConditionCode;
import dev.lindsayhill.patient.service.api.model.enums.ConditionCodeType;
import java.time.ZonedDateTime;
import java.util.List;

@EntityView(Condition.class)
public interface ConditionView {

  @IdMapping
  Long getPk();

  @Mapping("recorder")
  CarePartyView getCareParty();

  String getConditionId();

  ZonedDateTime getOnsetDateTime();

  ZonedDateTime getAbatementDateTime();

  // Enum literals in Blaze mappings must be fully qualified and unquoted; 'X' is a String
  @Mapping(
      "codes[conditionCodeType = dev.lindsayhill.patient.service.api.model.enums.ConditionCodeType.CONDITION_CODE].terminologyCode.display")
  List<String> getConditionCodeDisplayNames();

  @Mapping(
      "MIN(codes[conditionCodeType = dev.lindsayhill.patient.service.api.model.enums.ConditionCodeType.CLINICAL_STATUS].terminologyCode.code)")
  String getConditionClinicalStatus();

  @Mapping(
      "MIN(codes[conditionCodeType = dev.lindsayhill.patient.service.api.model.enums.ConditionCodeType.VERIFICATION_STATUS].terminologyCode.code)")
  String getVerificationStatus();

  String getRecordedText();

  /**
   * Lowercased alphabetically-first CONDITION_CODE display, one value per condition so search
   * results can be sorted on it. Not part of the response.
   */
  @JsonIgnore
  @MappingSubquery(ConditionNameSubqueryProvider.class)
  String getConditionName();

  class ConditionNameSubqueryProvider implements SubqueryProvider {
    @Override
    public <T> T createSubquery(SubqueryInitiator<T> initiator) {
      return initiator
          .from(ConditionCode.class, "nameCode")
          .select("MIN(LOWER(nameCode.terminologyCode.display))")
          .where("nameCode.condition.pk")
          .eqExpression("OUTER(pk)")
          .where("nameCode.conditionCodeType")
          .eq(ConditionCodeType.CONDITION_CODE)
          .end();
    }
  }
}
