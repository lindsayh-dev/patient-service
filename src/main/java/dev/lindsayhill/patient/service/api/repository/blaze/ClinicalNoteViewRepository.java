package dev.lindsayhill.patient.service.api.repository.blaze;

import com.blazebit.persistence.spring.data.repository.EntityViewRepository;
import dev.lindsayhill.patient.service.api.controller.dto.ClinicalNoteView;
import org.springframework.stereotype.Repository;

@Repository
public interface ClinicalNoteViewRepository extends EntityViewRepository<ClinicalNoteView, Long> {

  ClinicalNoteView findByPk(Long pk);
}
