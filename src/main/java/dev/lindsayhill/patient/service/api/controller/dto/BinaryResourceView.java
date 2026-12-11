package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import dev.lindsayhill.patient.service.api.model.entity.BinaryResource;

/** A document reference attachment with its content. */
@EntityView(BinaryResource.class)
public interface BinaryResourceView {

  @IdMapping
  Long getPk();

  String getContentType();

  /** The decoded content, serialized as base64. */
  byte[] getData();
}
