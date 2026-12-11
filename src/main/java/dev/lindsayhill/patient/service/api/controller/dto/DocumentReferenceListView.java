package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.SubqueryInitiator;
import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import com.blazebit.persistence.view.Mapping;
import com.blazebit.persistence.view.MappingSubquery;
import com.blazebit.persistence.view.SubqueryProvider;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReference;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReferenceCode;
import dev.lindsayhill.patient.service.api.model.enums.DocumentReferenceStatus;
import java.time.ZonedDateTime;

/** Document reference as returned in search results, without its attachment details. */
@EntityView(DocumentReference.class)
public interface DocumentReferenceListView {

  @IdMapping
  Long getPk();

  String getDocumentReferenceId();

  DocumentReferenceStatus getStatus();

  /** Alphabetically-first type code display, one value per document reference. */
  @MappingSubquery(CodeDisplaySubqueryProvider.class)
  String getCodeDisplay();

  String getRecordedText();

  @Mapping("author.display")
  String getAuthorDisplay();

  ZonedDateTime getDocumentDate();

  class CodeDisplaySubqueryProvider implements SubqueryProvider {
    @Override
    public <T> T createSubquery(SubqueryInitiator<T> initiator) {
      return initiator
          .from(DocumentReferenceCode.class, "displayCode")
          .select("MIN(displayCode.terminologyCode.display)")
          .where("displayCode.documentReference.pk")
          .eqExpression("OUTER(pk)")
          .end();
    }
  }
}
