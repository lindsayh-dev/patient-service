package dev.lindsayhill.patient.service.api.repository.blaze;

import com.blazebit.persistence.spring.data.repository.EntityViewRepository;
import dev.lindsayhill.patient.service.api.controller.dto.MedicationRequestView;
import org.springframework.stereotype.Repository;

@Repository
public interface MedicationRequestViewRepository
    extends EntityViewRepository<MedicationRequestView, Long> {

  MedicationRequestView findByPk(Long pk);
}
