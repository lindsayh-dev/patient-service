package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirProcedureDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.Procedure;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ProcedureMapper {

  ProcedureMapper INSTANCE = org.mapstruct.factory.Mappers.getMapper(ProcedureMapper.class);

  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "patient", source = "patient")
  @Mapping(target = "performer", source = "performer")
  @Mapping(target = "codes", ignore = true)
  @Mapping(target = "procedureId", source = "fhirProcedureDto.id")
  @Mapping(target = "status", source = "fhirProcedureDto.status")
  @Mapping(target = "performedDateTime", source = "fhirProcedureDto.performedDateTime")
  @Mapping(target = "performedPeriodStart", source = "fhirProcedureDto.performedPeriod.start")
  @Mapping(target = "performedPeriodEnd", source = "fhirProcedureDto.performedPeriod.end")
  @Mapping(target = "recordedText", source = "recordedText")
  Procedure toProcedure(
      FhirProcedureDto fhirProcedureDto, Patient patient, String recordedText, CareParty performer);
}
