package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Condition;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ConditionMapper {

  ConditionMapper INSTANCE = org.mapstruct.factory.Mappers.getMapper(ConditionMapper.class);

  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "patient", source = "patient")
  @Mapping(target = "recorder", source = "recorder")
  @Mapping(target = "codes", ignore = true)
  @Mapping(target = "conditionId", source = "fhirConditionDto.id")
  @Mapping(target = "onsetDateTime", source = "fhirConditionDto.onsetDateTime")
  @Mapping(target = "abatementDateTime", source = "fhirConditionDto.abatementDateTime")
  @Mapping(target = "recordedText", source = "recordedText")
  Condition toCondition(
      FhirConditionDto fhirConditionDto, Patient patient, String recordedText, CareParty recorder);
}
