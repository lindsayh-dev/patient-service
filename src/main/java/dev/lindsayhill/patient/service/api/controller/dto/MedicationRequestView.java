package dev.lindsayhill.patient.service.api.controller.dto;

import com.blazebit.persistence.view.EntityView;
import com.blazebit.persistence.view.MappingSingular;
import dev.lindsayhill.patient.service.api.model.entity.MedicationRequest;
import dev.lindsayhill.patient.service.api.model.entity.json.MedicalRequestDosageInstruction;
import java.util.List;

/** Medication request with its dosage instructions, returned as stored in the JSONB column. */
@EntityView(MedicationRequest.class)
public interface MedicationRequestView extends MedicationRequestListView {

  // The JSONB column is one basic value, not a collection Blaze should join
  @MappingSingular
  List<MedicalRequestDosageInstruction> getDosageInstructions();
}
