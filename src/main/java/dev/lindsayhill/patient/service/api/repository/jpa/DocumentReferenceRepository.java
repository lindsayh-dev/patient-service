package dev.lindsayhill.patient.service.api.repository.jpa;

import dev.lindsayhill.patient.service.api.model.entity.DocumentReference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentReferenceRepository extends JpaRepository<DocumentReference, Long> {

  DocumentReference findByPatientPkAndDocumentReferenceId(
      Long patientPk, String documentReferenceId);
}
