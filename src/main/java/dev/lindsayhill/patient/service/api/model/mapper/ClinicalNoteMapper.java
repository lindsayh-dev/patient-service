package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirClinicalNoteDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.ClinicalNote;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ClinicalNoteMapper {

  ClinicalNoteMapper INSTANCE = org.mapstruct.factory.Mappers.getMapper(ClinicalNoteMapper.class);

  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "patient", source = "patient")
  @Mapping(target = "author", source = "author")
  @Mapping(target = "clinicalNoteId", source = "fhirClinicalNoteDto.id")
  @Mapping(target = "status", source = "fhirClinicalNoteDto.status")
  @Mapping(target = "noteDate", source = "fhirClinicalNoteDto.date")
  @Mapping(target = "content", source = "fhirClinicalNoteDto.content")
  ClinicalNote toClinicalNote(
      FhirClinicalNoteDto fhirClinicalNoteDto, Patient patient, CareParty author);
}
