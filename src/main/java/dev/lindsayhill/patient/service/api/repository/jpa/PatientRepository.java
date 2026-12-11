package dev.lindsayhill.patient.service.api.repository.jpa;

import dev.lindsayhill.patient.service.api.model.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {

  Patient findByPatientId(String patientId);
}
