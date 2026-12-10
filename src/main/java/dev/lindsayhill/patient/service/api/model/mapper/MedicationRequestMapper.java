package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirMedicationRequestDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.MedicationRequest;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface MedicationRequestMapper {

  MedicationRequestMapper INSTANCE =
      org.mapstruct.factory.Mappers.getMapper(MedicationRequestMapper.class);

  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "patient", source = "patient")
  @Mapping(target = "requester", source = "requester")
  @Mapping(target = "codes", ignore = true)
  @Mapping(target = "medicationRequestId", source = "fhirMedicationRequestDto.id")
  @Mapping(target = "status", source = "fhirMedicationRequestDto.status")
  @Mapping(target = "intent", source = "fhirMedicationRequestDto.intent")
  @Mapping(target = "authoredOn", source = "fhirMedicationRequestDto.authoredOn")
  @Mapping(target = "dosageInstructions", source = "fhirMedicationRequestDto.dosageInstruction")
  @Mapping(target = "recordedText", source = "recordedText")
  MedicationRequest toMedicationRequest(
      FhirMedicationRequestDto fhirMedicationRequestDto,
      Patient patient,
      String recordedText,
      CareParty requester);
}
