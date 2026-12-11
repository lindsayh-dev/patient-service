package dev.lindsayhill.patient.service.api.repository.blaze;

import com.blazebit.persistence.spring.data.repository.EntityViewRepository;
import dev.lindsayhill.patient.service.api.controller.dto.ObservationView;
import org.springframework.stereotype.Repository;

@Repository
public interface ObservationViewRepository extends EntityViewRepository<ObservationView, Long> {

  ObservationView findByPk(Long pk);
}
