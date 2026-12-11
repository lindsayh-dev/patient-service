package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import dev.lindsayhill.patient.service.api.model.entity.PatientName;
import dev.lindsayhill.patient.service.api.model.enums.PatientNameType;

@EntityView(PatientName.class)
public interface PatientNameView {

  @IdMapping
  Long getPk();

  PatientNameType getNameType();

  String getFirstName();

  String getFamilyName();

  String getGivenName();
}
