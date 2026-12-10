package dev.lindsayhill.patient.service.api.repository;

import dev.lindsayhill.patient.service.api.model.entity.Procedure;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcedureRepository extends JpaRepository<Procedure, Long> {

  Procedure findByPatientPkAndProcedureId(Long patientPk, String procedureId);
}
