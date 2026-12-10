package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirClinicalStatusCodingDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirVerificationStatusCodingDto;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import java.util.Set;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.util.CollectionUtils;

@Mapper
public interface TerminologyCodeMapper {

  TerminologyCodeMapper INSTANCE =
      org.mapstruct.factory.Mappers.getMapper(TerminologyCodeMapper.class);

  /** Stores the status enum as its FHIR code string, with the enum's display. */
  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "codeSystem", source = "system")
  @Mapping(target = "code", source = "code.value")
  @Mapping(target = "display", source = "code.display")
  TerminologyCode toTerminologyCode(FhirClinicalStatusCodingDto fhirClinicalStatusCodingDto);

  /** Stores the status enum as its FHIR code string, with the enum's display. */
  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "codeSystem", source = "system")
  @Mapping(target = "code", source = "code.value")
  @Mapping(target = "display", source = "code.display")
  TerminologyCode toTerminologyCode(
      FhirVerificationStatusCodingDto fhirVerificationStatusCodingDto);

  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "display", source = "display")
  @Mapping(target = "codeSystem", source = "system")
  @Mapping(target = "code", source = "code")
  TerminologyCode toTerminologyCode(
      FhirCodingExtendedDto.FhirCodingDisplayDto fhirCodingDisplayDto);

  Set<TerminologyCode> fromClinicalStatusCodings(
      Set<FhirClinicalStatusCodingDto> fhirClinicalStatusCodingDtos);

  Set<TerminologyCode> fromVerificationStatusCodings(
      Set<FhirVerificationStatusCodingDto> fhirVerificationStatusCodingDtos);

  Set<TerminologyCode> fromDisplayCodings(
      Set<FhirCodingExtendedDto.FhirCodingDisplayDto> fhirCodingDisplayDtos);

  default Set<TerminologyCode> fromExtendedCode(FhirCodingExtendedDto fhirCodingExtendedDto) {
    if (fhirCodingExtendedDto == null
        || CollectionUtils.isEmpty(fhirCodingExtendedDto.getCoding())) {
      throw new IllegalArgumentException("FhirCodingExtendedDto cannot be null or empty");
    }
    return fromDisplayCodings(fhirCodingExtendedDto.getCoding());
  }
}
