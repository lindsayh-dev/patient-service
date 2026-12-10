package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirObservationDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Observation;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ObservationMapper {

  ObservationMapper INSTANCE = org.mapstruct.factory.Mappers.getMapper(ObservationMapper.class);

  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "patient", source = "patient")
  @Mapping(target = "performer", source = "performer")
  @Mapping(target = "codes", ignore = true)
  @Mapping(target = "values", ignore = true)
  @Mapping(target = "observationId", source = "fhirObservationDto.id")
  @Mapping(target = "status", source = "fhirObservationDto.status")
  @Mapping(target = "effectiveDateTime", source = "fhirObservationDto.effectiveDateTime")
  @Mapping(target = "recordedText", source = "recordedText")
  Observation toObservation(
      FhirObservationDto fhirObservationDto,
      Patient patient,
      String recordedText,
      CareParty performer);
}
