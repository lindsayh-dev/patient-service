package dev.lindsayhill.patient.service.api.repository.blaze;

import com.blazebit.persistence.spring.data.repository.EntityViewRepository;
import dev.lindsayhill.patient.service.api.controller.dto.ConditionView;
import org.springframework.stereotype.Repository;

@Repository
public interface ConditionViewRepository extends EntityViewRepository<ConditionView, Long> {

  ConditionView findByPk(Long pk);
}
