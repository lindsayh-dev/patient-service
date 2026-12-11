package dev.lindsayhill.patient.service.api.service;

import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.repository.jpa.CarePartyRepository;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Strings;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CarePartyService {

  private final CarePartyRepository carePartyRepository;

  @Transactional
  public CareParty findOrCreate(CareParty incoming) {
    CareParty existing =
        carePartyRepository.findByCarePartyTypeAndCarePartyValue(
            incoming.getCarePartyType(), incoming.getCarePartyValue());
    if (existing == null) {
      return carePartyRepository.save(incoming);
    }

    if (!Strings.CS.equals(incoming.getDisplay(), existing.getDisplay())) {
      existing.setDisplay(incoming.getDisplay());
      existing = carePartyRepository.save(existing);
    }
    return existing;
  }
}
