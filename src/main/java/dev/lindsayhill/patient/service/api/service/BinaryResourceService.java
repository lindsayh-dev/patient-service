package dev.lindsayhill.patient.service.api.service;

import dev.lindsayhill.patient.service.api.model.dto.FhirBinaryDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirAttachmentDto;
import dev.lindsayhill.patient.service.api.model.entity.BinaryResource;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReference;
import dev.lindsayhill.patient.service.api.model.mapper.BinaryResourceMapper;
import dev.lindsayhill.patient.service.api.repository.jpa.BinaryResourceRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BinaryResourceService {

  private final BinaryResourceRepository binaryResourceRepository;

  public BinaryResource findByBinaryId(String binaryId) {
    return binaryResourceRepository.findByBinaryId(binaryId);
  }

  /**
   * Saves a validated FHIR Binary with its base64 data decoded, or if one with the same binaryId
   * already exists, updates its content type and data. It is not linked to a document reference
   * here; see {@link #linkToDocumentReference}.
   */
  @Transactional
  public BinaryResource processBinary(FhirBinaryDto dto) {
    BinaryResource incoming = BinaryResourceMapper.INSTANCE.toBinaryResource(dto);

    BinaryResource existing = findByBinaryId(incoming.getBinaryId());
    if (existing == null) {
      return binaryResourceRepository.save(incoming);
    }

    existing.setContentType(incoming.getContentType());
    existing.setData(incoming.getData());
    return binaryResourceRepository.save(existing);
  }

  /**
   * Links the Binary with this binaryId to a saved document reference, or returns {@code null} if
   * no such Binary has been loaded. Binaries must be loaded before the document references that use
   * them.
   */
  @Transactional
  public BinaryResource linkToDocumentReference(
      String binaryId, DocumentReference documentReference) {
    BinaryResource binary = findByBinaryId(binaryId);
    if (binary == null) {
      log.warn(
          "Binary not found for document reference, binaryId={}, documentReferenceId={}."
              + " Skipping attachment.",
          binaryId,
          documentReference.getDocumentReferenceId());
      return null;
    }
    DocumentReference current = binary.getDocumentReference();
    if (current != null && !current.getPk().equals(documentReference.getPk())) {
      log.warn(
          "Binary is already linked to another document reference, relinking. binaryId={},"
              + " fromDocumentReferenceId={}, toDocumentReferenceId={}",
          binaryId,
          current.getDocumentReferenceId(),
          documentReference.getDocumentReferenceId());
    }
    binary.setDocumentReference(documentReference);
    return binaryResourceRepository.save(binary);
  }

  /**
   * Saves an attachment's inline data as a Binary with no binaryId, linked to a saved document
   * reference. Returns {@code null} if the attachment has no content type.
   */
  @Transactional
  public BinaryResource saveInline(
      FhirAttachmentDto attachment, DocumentReference documentReference) {
    if (StringUtils.isBlank(attachment.getContentType())) {
      log.warn(
          "Inline attachment has no content type, documentReferenceId={}. Skipping attachment.",
          documentReference.getDocumentReferenceId());
      return null;
    }
    BinaryResource binary = BinaryResourceMapper.INSTANCE.toBinaryResource(attachment);
    binary.setDocumentReference(documentReference);
    return binaryResourceRepository.save(binary);
  }

  /**
   * Detaches a document reference's binaries before its attachments are replaced: inline ones are
   * deleted, and Binary resources are unlinked but kept.
   */
  @Transactional
  public void detachAll(DocumentReference documentReference) {
    List<BinaryResource> binaries = List.copyOf(documentReference.getBinaries());
    documentReference.getBinaries().clear();
    for (BinaryResource binary : binaries) {
      if (binary.getBinaryId() == null) {
        binaryResourceRepository.delete(binary);
      } else {
        binary.setDocumentReference(null);
        binaryResourceRepository.save(binary);
      }
    }
  }
}
