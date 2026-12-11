package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReference;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import org.apache.commons.lang3.StringUtils;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper
public interface DocumentReferenceMapper {

  DocumentReferenceMapper INSTANCE =
      org.mapstruct.factory.Mappers.getMapper(DocumentReferenceMapper.class);

  String BINARY_REFERENCE_PREFIX = "Binary/";

  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "patient", source = "patient")
  @Mapping(target = "author", source = "author")
  @Mapping(target = "typeCodes", ignore = true)
  @Mapping(target = "binaries", ignore = true)
  @Mapping(target = "documentReferenceId", source = "fhirDocumentReferenceDto.id")
  @Mapping(target = "status", source = "fhirDocumentReferenceDto.status")
  @Mapping(target = "documentDate", source = "fhirDocumentReferenceDto.date")
  @Mapping(target = "recordedText", source = "recordedText")
  DocumentReference toDocumentReference(
      FhirDocumentReferenceDto fhirDocumentReferenceDto,
      Patient patient,
      String recordedText,
      CareParty author);

  /** The id from a {@code Binary/<id>} url, or {@code null} if the url is not one. */
  @Named("toBinaryId")
  static String toBinaryId(String url) {
    if (!StringUtils.startsWith(url, BINARY_REFERENCE_PREFIX)) {
      return null;
    }
    return StringUtils.trimToNull(StringUtils.removeStart(url, BINARY_REFERENCE_PREFIX));
  }
}
