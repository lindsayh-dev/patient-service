package dev.lindsayhill.patient.service.api.repository.jpa;

import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TerminologyCodeRepository extends JpaRepository<TerminologyCode, Long> {

  TerminologyCode findByCodeSystemAndCode(String codeSystem, String code);
}
