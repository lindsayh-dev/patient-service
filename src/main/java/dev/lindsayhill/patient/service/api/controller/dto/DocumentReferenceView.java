package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.Mapping;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReference;
import java.util.List;

/** Document reference with its linked attachments and their content. */
@EntityView(DocumentReference.class)
public interface DocumentReferenceView extends DocumentReferenceListView {

  /** Linked attachments with their content, in attachment pk order. */
  @Mapping("binaries")
  List<BinaryResourceView> getAttachments();
}
