package dev.lindsayhill.patient.service.api.repository;

import dev.lindsayhill.patient.service.api.model.entity.Observation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ObservationRepository extends JpaRepository<Observation, Long> {

  Observation findByPatientPkAndObservationId(Long patientPk, String observationId);
}
