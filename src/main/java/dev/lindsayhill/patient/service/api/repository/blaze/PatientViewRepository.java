package dev.lindsayhill.patient.service.api.repository.blaze;

import com.blazebit.persistence.spring.data.repository.EntityViewRepository;
import dev.lindsayhill.patient.service.api.controller.dto.PatientView;
import org.springframework.stereotype.Repository;

@Repository
public interface PatientViewRepository extends EntityViewRepository<PatientView, Long> {

  PatientView findByPk(Long pk);
}
