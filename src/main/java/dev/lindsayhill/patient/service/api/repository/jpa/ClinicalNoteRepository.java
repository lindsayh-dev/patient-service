package dev.lindsayhill.patient.service.api.repository.jpa;

import dev.lindsayhill.patient.service.api.model.entity.ClinicalNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ClinicalNoteRepository extends JpaRepository<ClinicalNote, Long> {

  ClinicalNote findByPatientPkAndClinicalNoteId(Long patientPk, String clinicalNoteId);
}
