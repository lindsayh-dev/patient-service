package dev.lindsayhill.patient.service.api.repository.jpa;

import dev.lindsayhill.patient.service.api.model.entity.MedicationRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MedicationRequestRepository extends JpaRepository<MedicationRequest, Long> {

  MedicationRequest findByPatientPkAndMedicationRequestId(
      Long patientPk, String medicationRequestId);
}
