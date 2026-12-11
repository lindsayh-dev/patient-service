package dev.lindsayhill.patient.service.api.repository.blaze;

import com.blazebit.persistence.spring.data.repository.EntityViewRepository;
import dev.lindsayhill.patient.service.api.controller.dto.ProcedureView;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcedureViewRepository extends EntityViewRepository<ProcedureView, Long> {

  ProcedureView findByPk(Long pk);
}
