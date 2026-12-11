package dev.lindsayhill.patient.service.api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.lindsayhill.patient.service.api.model.dto.FhirBinaryDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirAttachmentDto;
import dev.lindsayhill.patient.service.api.model.entity.BinaryResource;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReference;
import dev.lindsayhill.patient.service.api.repository.jpa.BinaryResourceRepository;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BinaryResourceServiceTest {

  private static final byte[] PDF_BYTES = "%PDF-1.4".getBytes(StandardCharsets.UTF_8);

  @Mock private BinaryResourceRepository binaryResourceRepository;

  @InjectMocks private BinaryResourceService binaryResourceService;

  @Captor private ArgumentCaptor<BinaryResource> binaryCaptor;
  @Captor private ArgumentCaptor<String> binaryIdCaptor;

  private static FhirBinaryDto dto() {
    return FhirBinaryDto.builder()
        .id("b1")
        .contentType("application/pdf")
        .data(Base64.getEncoder().encodeToString(PDF_BYTES))
        .build();
  }

  private void verifyLookup() {
    verify(binaryResourceRepository).findByBinaryId(binaryIdCaptor.capture());
    assertThat(binaryIdCaptor.getValue()).isEqualTo("b1");
  }

  @Test
  void processBinary_new_savesDecodedData() {
    binaryResourceService.processBinary(dto());

    BinaryResource expected =
        BinaryResource.builder()
            .binaryId("b1")
            .contentType("application/pdf")
            .data(PDF_BYTES)
            .build();
    verifyLookup();
    verify(binaryResourceRepository).save(binaryCaptor.capture());
    assertThat(binaryCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void processBinary_existing_updatesContentTypeAndData() {
    BinaryResource existing =
        BinaryResource.builder()
            .pk(9L)
            .binaryId("b1")
            .contentType("text/plain")
            .data("old".getBytes(StandardCharsets.UTF_8))
            .build();
    when(binaryResourceRepository.findByBinaryId("b1")).thenReturn(existing);

    binaryResourceService.processBinary(dto());

    BinaryResource expected =
        BinaryResource.builder()
            .pk(9L)
            .binaryId("b1")
            .contentType("application/pdf")
            .data(PDF_BYTES)
            .build();
    verifyLookup();
    verify(binaryResourceRepository).save(binaryCaptor.capture());
    assertThat(binaryCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
  }

  private static DocumentReference documentReference(long pk, String id) {
    return DocumentReference.builder().pk(pk).documentReferenceId(id).build();
  }

  private static BinaryResource savedBinary() {
    return BinaryResource.builder()
        .pk(9L)
        .binaryId("b1")
        .contentType("application/pdf")
        .data(PDF_BYTES)
        .build();
  }

  @Test
  void linkToDocumentReference_found_setsDocumentReferenceAndSaves() {
    BinaryResource binary = savedBinary();
    DocumentReference doc = documentReference(10L, "d1");
    when(binaryResourceRepository.findByBinaryId("b1")).thenReturn(binary);
    when(binaryResourceRepository.save(binary)).thenReturn(binary);

    BinaryResource result = binaryResourceService.linkToDocumentReference("b1", doc);

    verifyLookup();
    assertThat(result).isSameAs(binary);
    assertThat(binary.getDocumentReference()).isSameAs(doc);
    verify(binaryResourceRepository).save(binary);
  }

  @Test
  void linkToDocumentReference_linkedToAnother_relinks() {
    BinaryResource binary = savedBinary();
    binary.setDocumentReference(documentReference(11L, "d2"));
    DocumentReference doc = documentReference(10L, "d1");
    when(binaryResourceRepository.findByBinaryId("b1")).thenReturn(binary);

    binaryResourceService.linkToDocumentReference("b1", doc);

    assertThat(binary.getDocumentReference()).isSameAs(doc);
    verify(binaryResourceRepository).save(binary);
  }

  @Test
  void linkToDocumentReference_notFound_returnsNullWithoutSaving() {
    BinaryResource result =
        binaryResourceService.linkToDocumentReference("b1", documentReference(10L, "d1"));

    verifyLookup();
    assertThat(result).isNull();
    verify(binaryResourceRepository, never()).save(any());
  }

  @Test
  void saveInline_savesDecodedDataWithoutBinaryId() {
    DocumentReference doc = documentReference(10L, "d1");
    FhirAttachmentDto attachment =
        FhirAttachmentDto.builder()
            .contentType("application/pdf")
            .data(Base64.getEncoder().encodeToString(PDF_BYTES))
            .build();

    binaryResourceService.saveInline(attachment, doc);

    BinaryResource expected =
        BinaryResource.builder()
            .contentType("application/pdf")
            .data(PDF_BYTES)
            .documentReference(doc)
            .build();
    verify(binaryResourceRepository).save(binaryCaptor.capture());
    assertThat(binaryCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void saveInline_noContentType_skips() {
    FhirAttachmentDto attachment =
        FhirAttachmentDto.builder().data(Base64.getEncoder().encodeToString(PDF_BYTES)).build();

    BinaryResource result =
        binaryResourceService.saveInline(attachment, documentReference(10L, "d1"));

    assertThat(result).isNull();
    verifyNoInteractions(binaryResourceRepository);
  }

  @Test
  void detachAll_deletesInlineAndUnlinksBinaries() {
    DocumentReference doc = documentReference(10L, "d1");
    BinaryResource linked = savedBinary();
    BinaryResource inline =
        BinaryResource.builder().pk(8L).contentType("text/plain").data(PDF_BYTES).build();
    doc.addBinary(linked);
    doc.addBinary(inline);

    binaryResourceService.detachAll(doc);

    assertThat(doc.getBinaries()).isEmpty();
    assertThat(linked.getDocumentReference()).isNull();
    verify(binaryResourceRepository).save(linked);
    verify(binaryResourceRepository).delete(inline);
    verify(binaryResourceRepository, never()).delete(linked);
  }
}
