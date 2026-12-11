package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.view.EntityView;
import dev.lindsayhill.patient.service.api.model.entity.ClinicalNote;

/** Clinical note with its content. */
@EntityView(ClinicalNote.class)
public interface ClinicalNoteView extends ClinicalNoteListView {

  String getContent();
}
