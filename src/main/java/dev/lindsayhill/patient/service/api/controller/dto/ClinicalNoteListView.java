package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.IdMapping;
import com.blazebit.persistence.view.Mapping;
import dev.lindsayhill.patient.service.api.model.entity.ClinicalNote;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalNoteStatus;
import java.time.ZonedDateTime;

/** Clinical note as returned in search results, without its content. */
@EntityView(ClinicalNote.class)
public interface ClinicalNoteListView {

  @IdMapping
  Long getPk();

  String getClinicalNoteId();

  ClinicalNoteStatus getStatus();

  @Mapping("author.display")
  String getAuthorDisplay();

  ZonedDateTime getNoteDate();
}
