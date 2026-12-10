package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirReferenceDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import lombok.experimental.UtilityClass;
import org.apache.commons.lang3.StringUtils;

@UtilityClass
public class CarePartyMapper {

  public static CareParty toCareParty(FhirReferenceDto fhirReferenceDto) {
    String[] referenceArray = StringUtils.split(fhirReferenceDto.getReference(), "/");
    if (referenceArray.length != 2) {
      throw new IllegalArgumentException(
          "Invalid reference format: " + fhirReferenceDto.getReference());
    }
    return CareParty.builder()
        .carePartyType(referenceArray[0])
        .carePartyValue(referenceArray[1])
        .display(fhirReferenceDto.getDisplay())
        .build();
  }
}
