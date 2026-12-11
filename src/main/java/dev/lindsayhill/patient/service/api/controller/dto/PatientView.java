package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.SubqueryInitiator;
import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import com.blazebit.persistence.view.Mapping;
import com.blazebit.persistence.view.MappingSubquery;
import com.blazebit.persistence.view.SubqueryProvider;
import com.fasterxml.jackson.annotation.JsonIgnore;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.PatientName;
import dev.lindsayhill.patient.service.api.model.enums.Gender;
import java.time.ZonedDateTime;
import java.util.List;

@EntityView(Patient.class)
public interface PatientView {

  @IdMapping
  Long getPk();

  String getPatientId();

  List<PatientNameView> getPatientNames();

  Gender getGender();

  ZonedDateTime getBirthDate();

  Boolean getIsActive();

  /** Lowercased patientId, for case-insensitive sorting. Not part of the response. */
  @JsonIgnore
  @Mapping("LOWER(patientId)")
  String getSortPatientId();

  /**
   * Lowercased alphabetically-first "given family" name, one value per patient so search results
   * can be sorted by name. Not part of the response.
   */
  @JsonIgnore
  @MappingSubquery(SortNameSubqueryProvider.class)
  String getSortName();

  class SortNameSubqueryProvider implements SubqueryProvider {
    @Override
    public <T> T createSubquery(SubqueryInitiator<T> initiator) {
      return initiator
          .from(PatientName.class, "sortName")
          .select(
              "MIN(LOWER(TRIM(CONCAT(COALESCE(sortName.givenName, ''), ' ', COALESCE(sortName.familyName, '')))))")
          .where("sortName.patient.pk")
          .eqExpression("OUTER(pk)")
          .end();
    }
  }
}
