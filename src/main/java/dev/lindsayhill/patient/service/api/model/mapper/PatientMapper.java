package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import java.util.Objects;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(uses = {PatientNameMapper.class})
public interface PatientMapper {

  PatientMapper INSTANCE = org.mapstruct.factory.Mappers.getMapper(PatientMapper.class);

  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "patientId", source = "id")
  @Mapping(target = "patientNames", source = "fhirPatientNames")
  @Mapping(target = "gender", source = "gender")
  Patient toPatient(FhirPatientDto fhirPatientDto);

  @AfterMapping
  default void cleanUpPatientNames(@MappingTarget Patient patient) {
    if (patient.getPatientNames() != null) {
      patient.getPatientNames().removeIf(Objects::isNull);
      patient.getPatientNames().forEach(name -> name.setPatient(patient));
    }
  }
}
