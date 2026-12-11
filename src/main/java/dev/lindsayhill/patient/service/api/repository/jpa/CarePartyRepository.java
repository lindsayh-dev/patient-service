package dev.lindsayhill.patient.service.api.repository.jpa;

import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CarePartyRepository extends JpaRepository<CareParty, Long> {

  CareParty findByCarePartyTypeAndCarePartyValue(String carePartyType, String carePartyValue);
}
