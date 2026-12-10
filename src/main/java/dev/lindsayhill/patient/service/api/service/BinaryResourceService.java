package dev.lindsayhill.patient.service.api.service;

import dev.lindsayhill.patient.service.api.model.dto.FhirBinaryDto;
import dev.lindsayhill.patient.service.api.model.entity.BinaryResource;
import dev.lindsayhill.patient.service.api.model.mapper.BinaryResourceMapper;
import dev.lindsayhill.patient.service.api.repository.BinaryResourceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BinaryResourceService {

  private final BinaryResourceRepository binaryResourceRepository;

  public BinaryResource findByBinaryId(String binaryId) {
    return binaryResourceRepository.findByBinaryId(binaryId);
  }

  /**
   * Saves a validated FHIR Binary with its base64 data decoded, or if one with the same binaryId
   * already exists, updates its content type and data.
   */
  @Transactional
  public BinaryResource processBinary(FhirBinaryDto dto) {
    BinaryResource incoming = BinaryResourceMapper.INSTANCE.toBinaryResource(dto);

    BinaryResource existing = findByBinaryId(incoming.getBinaryId());
    if (existing == null) {
      return binaryResourceRepository.save(incoming);
    }

    existing.setContentType(incoming.getContentType());
    existing.setData(incoming.getData());
    return binaryResourceRepository.save(existing);
  }
}
