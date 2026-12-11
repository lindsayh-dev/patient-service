package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.SubqueryInitiator;
import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import com.blazebit.persistence.view.Mapping;
import com.blazebit.persistence.view.MappingSubquery;
import com.blazebit.persistence.view.SubqueryProvider;
import dev.lindsayhill.patient.service.api.model.entity.Procedure;
import dev.lindsayhill.patient.service.api.model.entity.ProcedureCode;
import dev.lindsayhill.patient.service.api.model.enums.ProcedureStatus;
import java.time.ZonedDateTime;

@EntityView(Procedure.class)
public interface ProcedureView {

  @IdMapping
  Long getPk();

  String getProcedureId();

  ProcedureStatus getStatus();

  /** Alphabetically-first code display, one value per procedure. */
  @MappingSubquery(CodeDisplaySubqueryProvider.class)
  String getCodeDisplay();

  String getRecordedText();

  ZonedDateTime getPerformedDateTime();

  @Mapping("performer.display")
  String getPerformerDisplay();

  class CodeDisplaySubqueryProvider implements SubqueryProvider {
    @Override
    public <T> T createSubquery(SubqueryInitiator<T> initiator) {
      return initiator
          .from(ProcedureCode.class, "displayCode")
          .select("MIN(displayCode.terminologyCode.display)")
          .where("displayCode.procedure.pk")
          .eqExpression("OUTER(pk)")
          .end();
    }
  }
}
