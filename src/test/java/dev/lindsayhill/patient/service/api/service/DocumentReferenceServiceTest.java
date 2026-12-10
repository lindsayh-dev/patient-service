package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_ID;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_PK;
import static dev.lindsayhill.patient.service.api.FhirTestData.SNOMED;
import static dev.lindsayhill.patient.service.api.FhirTestData.careParty;
import static dev.lindsayhill.patient.service.api.FhirTestData.code;
import static dev.lindsayhill.patient.service.api.FhirTestData.coding;
import static dev.lindsayhill.patient.service.api.FhirTestData.concept;
import static dev.lindsayhill.patient.service.api.FhirTestData.findOrCreateFrom;
import static dev.lindsayhill.patient.service.api.FhirTestData.patient;
import static dev.lindsayhill.patient.service.api.FhirTestData.reference;
import static dev.lindsayhill.patient.service.api.FhirTestData.savedCode;
import static dev.lindsayhill.patient.service.api.FhirTestData.subject;
import static dev.lindsayhill.patient.service.api.FhirTestData.utc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirAttachmentDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirDocumentContentDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReference;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReferenceContent;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.DocumentReferenceStatus;
import dev.lindsayhill.patient.service.api.repository.DocumentReferenceRepository;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DocumentReferenceServiceTest {

  private static final byte[] NOTE_BYTES = "Discharge note".getBytes(StandardCharsets.UTF_8);

  @Mock private DocumentReferenceRepository documentReferenceRepository;
  @Mock private PatientService patientService;
  @Mock private CarePartyService carePartyService;
  @Mock private TerminologyCodeService terminologyCodeService;

  @InjectMocks private DocumentReferenceService documentReferenceService;

  @Captor private ArgumentCaptor<String> patientIdCaptor;

  @Captor private ArgumentCaptor<Long> patientPkCaptor;

  @Captor private ArgumentCaptor<String> idCaptor;

  @Captor private ArgumentCaptor<DocumentReference> documentReferenceCaptor;
  @Captor private ArgumentCaptor<CareParty> carePartyCaptor;
  @Captor private ArgumentCaptor<TerminologyCode> codeCaptor;

  private final Patient patient = patient();
  private final CareParty author = careParty("Practitioner", "dr-1", "Dr One");
  private final TerminologyCode summary = savedCode(51L, SNOMED, "373942005", "Summary");
  private final TerminologyCode report = savedCode(52L, SNOMED, "371525003", "Report");

  private static FhirDocumentReferenceDto.FhirDocumentReferenceDtoBuilder dto() {
    return FhirDocumentReferenceDto.builder()
        .id("d1")
        .status(DocumentReferenceStatus.CURRENT)
        .type(concept("Discharge summary", coding("373942005", "Summary")))
        .subject(subject())
        .date(utc(2024, 6, 1))
        .author(
            List.of(reference("Practitioner/dr-1", "Dr One"), reference("Practitioner/dr-2", null)))
        .content(
            List.of(
                content(
                    FhirAttachmentDto.builder().contentType("application/pdf").url("Binary/b1")),
                content(
                    FhirAttachmentDto.builder()
                        .contentType("text/plain")
                        .data(Base64.getEncoder().encodeToString(NOTE_BYTES)))));
  }

  private static FhirDocumentContentDto content(
      FhirAttachmentDto.FhirAttachmentDtoBuilder attachment) {
    return FhirDocumentContentDto.builder().attachment(attachment.build()).build();
  }

  private static DocumentReferenceContent binaryContent() {
    return DocumentReferenceContent.builder()
        .contentType("application/pdf")
        .url("Binary/b1")
        .binaryId("b1")
        .build();
  }

  private static DocumentReferenceContent inlineContent() {
    return DocumentReferenceContent.builder().contentType("text/plain").data(NOTE_BYTES).build();
  }

  private DocumentReference.DocumentReferenceBuilder<?, ?> expectedBuilder() {
    return DocumentReference.builder()
        .patient(patient)
        .documentReferenceId("d1")
        .status(DocumentReferenceStatus.CURRENT)
        .documentDate(utc(2024, 6, 1));
  }

  @Test
  void processDocumentReference_new_savesWithFirstAuthorCodesAndContents() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(author);
    when(terminologyCodeService.findOrCreate(any())).thenAnswer(findOrCreateFrom(summary));

    documentReferenceService.processDocumentReference(dto().build());

    DocumentReference expected =
        expectedBuilder().recordedText("Discharge summary").author(author).build();
    expected.addTypeCode(summary);
    expected.addContent(binaryContent());
    expected.addContent(inlineContent());

    verify(patientService).findByPatientId(patientIdCaptor.capture());

    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);

    verify(documentReferenceRepository)
        .findByPatientPkAndDocumentReferenceId(patientPkCaptor.capture(), idCaptor.capture());

    assertThat(patientPkCaptor.getValue()).isEqualTo(PATIENT_PK);

    assertThat(idCaptor.getValue()).isEqualTo("d1");
    verify(documentReferenceRepository).save(documentReferenceCaptor.capture());
    assertThat(documentReferenceCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);

    verify(carePartyService).findOrCreate(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue()).usingRecursiveComparison().isEqualTo(author);

    verify(terminologyCodeService).findOrCreate(codeCaptor.capture());
    assertThat(codeCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(code(SNOMED, "373942005", "Summary"));
  }

  @Test
  void processDocumentReference_newWithoutTypeOrAuthor_savesWithoutCodes() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    documentReferenceService.processDocumentReference(dto().type(null).author(null).build());

    DocumentReference expected = expectedBuilder().build();
    expected.addContent(binaryContent());
    expected.addContent(inlineContent());

    verify(documentReferenceRepository).save(documentReferenceCaptor.capture());
    assertThat(documentReferenceCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);
    verifyNoInteractions(carePartyService, terminologyCodeService);
  }

  @Test
  void processDocumentReference_existing_updatesFieldsSyncsCodesAndReplacesContents() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(terminologyCodeService.findOrCreate(any())).thenAnswer(findOrCreateFrom(summary, report));
    DocumentReference existing =
        expectedBuilder()
            .pk(10L)
            .status(DocumentReferenceStatus.SUPERSEDED)
            .recordedText("Old")
            .author(author)
            .documentDate(utc(2023, 6, 1))
            .build();
    existing.addTypeCode(report);
    existing.addContent(
        DocumentReferenceContent.builder().contentType("text/plain").url("Binary/old").build());
    when(documentReferenceRepository.findByPatientPkAndDocumentReferenceId(PATIENT_PK, "d1"))
        .thenReturn(existing);

    // Blank text falls back to the coding display; no author clears it
    documentReferenceService.processDocumentReference(
        dto().type(concept(null, coding("373942005", "Summary"))).author(List.of()).build());

    // report is removed and summary is added; the old content is replaced
    DocumentReference expected = expectedBuilder().pk(10L).recordedText("Summary").build();
    expected.addTypeCode(summary);
    expected.addContent(binaryContent());
    expected.addContent(inlineContent());

    verify(documentReferenceRepository).save(documentReferenceCaptor.capture());
    assertThat(documentReferenceCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);
    verifyNoInteractions(carePartyService);
  }

  @Test
  void processDocumentReference_patientNotFound_skips() {
    documentReferenceService.processDocumentReference(dto().build());

    verify(patientService).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(documentReferenceRepository, never()).save(any());
    verifyNoInteractions(carePartyService, terminologyCodeService);
  }

  @Test
  void processDocumentReference_invalidAuthorReference_skips() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    documentReferenceService.processDocumentReference(
        dto().author(List.of(reference("dr-1", null))).build());

    verifyNoInteractions(carePartyService, terminologyCodeService, documentReferenceRepository);
  }
}
