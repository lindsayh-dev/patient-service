package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;

@EntityView(CareParty.class)
public interface CarePartyView {

  @IdMapping
  Long getPk();

  String getCarePartyType();

  String getCarePartyValue();

  String getDisplay();
}
