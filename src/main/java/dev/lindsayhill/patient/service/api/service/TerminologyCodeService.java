package dev.lindsayhill.patient.service.api.service;

import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.repository.jpa.TerminologyCodeRepository;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TerminologyCodeService {

  private final TerminologyCodeRepository terminologyCodeRepository;

  @Transactional
  public TerminologyCode findOrCreate(TerminologyCode incoming) {
    if (StringUtils.isEmpty(incoming.getCodeSystem()) || StringUtils.isEmpty(incoming.getCode())) {
      throw new IllegalArgumentException("TerminologyCode must have a codeSystem and code");
    }
    TerminologyCode existing =
        terminologyCodeRepository.findByCodeSystemAndCode(
            incoming.getCodeSystem(), incoming.getCode());
    if (existing == null) {
      return terminologyCodeRepository.save(incoming);
    }
    return existing;
  }
}
