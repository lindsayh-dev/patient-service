package dev.lindsayhill.patient.service.api.model.mapper;

import dev.lindsayhill.patient.service.api.model.dto.FhirBinaryDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirAttachmentDto;
import dev.lindsayhill.patient.service.api.model.entity.BinaryResource;
import java.util.Base64;
import org.apache.commons.lang3.StringUtils;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper
public interface BinaryResourceMapper {

  BinaryResourceMapper INSTANCE =
      org.mapstruct.factory.Mappers.getMapper(BinaryResourceMapper.class);

  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "binaryId", source = "id")
  @Mapping(target = "documentReference", ignore = true)
  @Mapping(target = "contentType", source = "contentType")
  @Mapping(target = "data", source = "data", qualifiedByName = "decodeBase64")
  BinaryResource toBinaryResource(FhirBinaryDto fhirBinaryDto);

  /** Maps an attachment's inline data. It has no FHIR Binary id, so {@code binaryId} is null. */
  @Mapping(target = "pk", ignore = true)
  @Mapping(target = "createdDate", ignore = true)
  @Mapping(target = "updatedDate", ignore = true)
  @Mapping(target = "deletedDate", ignore = true)
  @Mapping(target = "binaryId", ignore = true)
  @Mapping(target = "documentReference", ignore = true)
  @Mapping(target = "contentType", source = "contentType")
  @Mapping(target = "data", source = "data", qualifiedByName = "decodeBase64")
  BinaryResource toBinaryResource(FhirAttachmentDto fhirAttachmentDto);

  /** Decodes base64 data, or returns {@code null} if blank. Validate with the DTO first. */
  @Named("decodeBase64")
  static byte[] decodeBase64(String data) {
    return StringUtils.isBlank(data) ? null : Base64.getDecoder().decode(data);
  }
}
