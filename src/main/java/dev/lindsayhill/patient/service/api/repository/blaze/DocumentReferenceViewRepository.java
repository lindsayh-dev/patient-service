package dev.lindsayhill.patient.service.api.repository.blaze;

import com.blazebit.persistence.spring.data.repository.EntityViewRepository;
import dev.lindsayhill.patient.service.api.controller.dto.DocumentReferenceView;
import org.springframework.stereotype.Repository;

@Repository
public interface DocumentReferenceViewRepository
    extends EntityViewRepository<DocumentReferenceView, Long> {

  DocumentReferenceView findByPk(Long pk);
}
