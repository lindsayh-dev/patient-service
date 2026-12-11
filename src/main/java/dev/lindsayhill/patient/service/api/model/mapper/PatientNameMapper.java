package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.controller.dto.PatientNameDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto;
import dev.lindsayhill.patient.service.api.model.entity.PatientName;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.springframework.util.CollectionUtils;

@Mapper
public interface PatientNameMapper {

  PatientNameMapper INSTANCE = org.mapstruct.factory.Mappers.getMapper(PatientNameMapper.class);

  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "patient", ignore = true)
  @Mapping(target = "givenName", source = "givenNames", qualifiedByName = "givenName")
  @Mapping(target = "firstName", source = "givenNames", qualifiedByName = "firstName")
  PatientName toPatientName(FhirPatientDto.FhirPatientName fhirPatientName);

  PatientNameDto toPatientNameDto(PatientName patientName);

  @Named("firstName")
  default String firstName(List<String> givenNames) {
    return CollectionUtils.isEmpty(givenNames) ? null : givenNames.getFirst();
  }

  @Named("givenName")
  default String givenName(List<String> givenNames) {
    return CollectionUtils.isEmpty(givenNames) ? null : String.join(" ", givenNames);
  }
}
