package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.BlazeTestSupport.sort;
import static dev.lindsayhill.patient.service.api.BlazeTestSupport.sorters;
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
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_LAST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.ASC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.blazebit.persistence.CriteriaBuilderFactory;
import com.blazebit.persistence.PagedList;
import com.blazebit.persistence.view.EntityViewManager;
import com.blazebit.persistence.view.Sorters;
import dev.lindsayhill.patient.service.api.BlazeTestSupport;
import dev.lindsayhill.patient.service.api.BlazeTestSupport.FluentQuery;
import dev.lindsayhill.patient.service.api.BlazeTestSupport.TestPagedList;
import dev.lindsayhill.patient.service.api.controller.dto.DocumentReferenceListView;
import dev.lindsayhill.patient.service.api.controller.dto.request.DocumentReferenceSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.DocumentReferenceSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirAttachmentDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirDocumentReferenceDto.FhirDocumentContentDto;
import dev.lindsayhill.patient.service.api.model.entity.BinaryResource;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReference;
import dev.lindsayhill.patient.service.api.model.entity.DocumentReferenceCode;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.DocumentReferenceStatus;
import dev.lindsayhill.patient.service.api.repository.jpa.DocumentReferenceRepository;
import dev.lindsayhill.patient.service.api.util.SearchUtils;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DocumentReferenceServiceTest {

  private static final byte[] NOTE_BYTES = "Discharge note".getBytes(StandardCharsets.UTF_8);

  private static final FhirAttachmentDto URL_ATTACHMENT =
      FhirAttachmentDto.builder().contentType("application/pdf").url("Binary/b1").build();
  private static final FhirAttachmentDto INLINE_ATTACHMENT =
      FhirAttachmentDto.builder()
          .contentType("text/plain")
          .data(Base64.getEncoder().encodeToString(NOTE_BYTES))
          .build();

  @Mock private DocumentReferenceRepository documentReferenceRepository;
  @Mock private PatientService patientService;
  @Mock private CarePartyService carePartyService;
  @Mock private TerminologyCodeService terminologyCodeService;
  @Mock private BinaryResourceService binaryResourceService;

  @Mock private EntityManager entityManager;
  @Mock private EntityViewManager entityViewManager;
  @Mock private CriteriaBuilderFactory builderFactory;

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

  private final BinaryResource linkedBinary =
      BinaryResource.builder().pk(1L).binaryId("b1").contentType("application/pdf").build();
  private final BinaryResource inlineBinary =
      BinaryResource.builder().pk(2L).contentType("text/plain").data(NOTE_BYTES).build();

  private static FhirDocumentReferenceDto.FhirDocumentReferenceDtoBuilder dto() {
    return FhirDocumentReferenceDto.builder()
        .id("d1")
        .status(DocumentReferenceStatus.CURRENT)
        .type(concept("Discharge summary", coding("373942005", "Summary")))
        .subject(subject())
        .date(utc(2024, 6, 1))
        .author(
            List.of(reference("Practitioner/dr-1", "Dr One"), reference("Practitioner/dr-2", null)))
        .content(List.of(content(URL_ATTACHMENT), content(INLINE_ATTACHMENT)));
  }

  private static FhirDocumentContentDto content(FhirAttachmentDto attachment) {
    return FhirDocumentContentDto.builder().attachment(attachment).build();
  }

  private DocumentReference.DocumentReferenceBuilder<?, ?> expectedBuilder() {
    return DocumentReference.builder()
        .patient(patient)
        .documentReferenceId("d1")
        .status(DocumentReferenceStatus.CURRENT)
        .documentDate(utc(2024, 6, 1));
  }

  private void stubSaveAndBinaries() {
    when(documentReferenceRepository.save(any())).then(returnsFirstArg());
    when(binaryResourceService.linkToDocumentReference(eq("b1"), any())).thenReturn(linkedBinary);
    when(binaryResourceService.saveInline(eq(INLINE_ATTACHMENT), any())).thenReturn(inlineBinary);
  }

  /** The saved document reference, compared without its binaries, which are checked separately. */
  private DocumentReference verifySaved(DocumentReference expected) {
    verify(documentReferenceRepository).save(documentReferenceCaptor.capture());
    DocumentReference saved = documentReferenceCaptor.getValue();
    assertThat(saved)
        .usingRecursiveComparison()
        // At any depth: typeCodes.documentReference points back to the saved docref
        .ignoringFieldsMatchingRegexes("(.*\\.)?binaries")
        .ignoringCollectionOrder()
        .isEqualTo(expected);
    return saved;
  }

  /** The url attachment links Binary b1 and the inline one is saved, both to the saved docref. */
  private void verifyBinariesAttached(DocumentReference saved) {
    verify(binaryResourceService).linkToDocumentReference("b1", saved);
    verify(binaryResourceService).saveInline(INLINE_ATTACHMENT, saved);
    assertThat(saved.getBinaries()).containsExactly(linkedBinary, inlineBinary);
    assertThat(linkedBinary.getDocumentReference()).isSameAs(saved);
    assertThat(inlineBinary.getDocumentReference()).isSameAs(saved);
  }

  @Test
  void processDocumentReference_new_savesWithFirstAuthorCodesAndBinaries() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(author);
    when(terminologyCodeService.findOrCreate(any())).thenAnswer(findOrCreateFrom(summary));
    stubSaveAndBinaries();

    documentReferenceService.processDocumentReference(dto().build());

    DocumentReference expected =
        expectedBuilder().recordedText("Discharge summary").author(author).build();
    expected.addTypeCode(summary);

    verify(patientService).findByPatientId(patientIdCaptor.capture());

    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);

    verify(documentReferenceRepository)
        .findByPatientPkAndDocumentReferenceId(patientPkCaptor.capture(), idCaptor.capture());

    assertThat(patientPkCaptor.getValue()).isEqualTo(PATIENT_PK);

    assertThat(idCaptor.getValue()).isEqualTo("d1");
    DocumentReference saved = verifySaved(expected);
    verifyBinariesAttached(saved);
    verify(binaryResourceService, never()).detachAll(any());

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
    stubSaveAndBinaries();

    documentReferenceService.processDocumentReference(dto().type(null).author(null).build());

    DocumentReference saved = verifySaved(expectedBuilder().build());
    verifyBinariesAttached(saved);
    verifyNoInteractions(carePartyService, terminologyCodeService);
  }

  @Test
  void processDocumentReference_binaryNotFound_savesWithoutThatAttachment() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(documentReferenceRepository.save(any())).then(returnsFirstArg());

    documentReferenceService.processDocumentReference(
        dto().type(null).author(null).content(List.of(content(URL_ATTACHMENT))).build());

    DocumentReference saved = verifySaved(expectedBuilder().build());
    verify(binaryResourceService).linkToDocumentReference("b1", saved);
    assertThat(saved.getBinaries()).isEmpty();
  }

  @Test
  void processDocumentReference_existing_updatesFieldsSyncsCodesAndReplacesBinaries() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(terminologyCodeService.findOrCreate(any())).thenAnswer(findOrCreateFrom(summary, report));
    stubSaveAndBinaries();
    DocumentReference existing =
        expectedBuilder()
            .pk(10L)
            .status(DocumentReferenceStatus.SUPERSEDED)
            .recordedText("Old")
            .author(author)
            .documentDate(utc(2023, 6, 1))
            .build();
    existing.addTypeCode(report);
    when(documentReferenceRepository.findByPatientPkAndDocumentReferenceId(PATIENT_PK, "d1"))
        .thenReturn(existing);

    // Blank text falls back to the coding display; no author clears it
    documentReferenceService.processDocumentReference(
        dto().type(concept(null, coding("373942005", "Summary"))).author(List.of()).build());

    // report is removed and summary is added; the old binaries are detached before re-attaching
    DocumentReference expected = expectedBuilder().pk(10L).recordedText("Summary").build();
    expected.addTypeCode(summary);

    DocumentReference saved = verifySaved(expected);
    assertThat(saved).isSameAs(existing);
    InOrder order = inOrder(binaryResourceService, documentReferenceRepository);
    order.verify(binaryResourceService).detachAll(existing);
    order.verify(documentReferenceRepository).save(existing);
    order.verify(binaryResourceService).linkToDocumentReference("b1", existing);
    verifyBinariesAttached(saved);
    verifyNoInteractions(carePartyService);
  }

  @Test
  void processDocumentReference_patientNotFound_skips() {
    documentReferenceService.processDocumentReference(dto().build());

    verify(patientService).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(documentReferenceRepository, never()).save(any());
    verifyNoInteractions(carePartyService, terminologyCodeService, binaryResourceService);
  }

  @Test
  void processDocumentReference_invalidAuthorReference_skips() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    documentReferenceService.processDocumentReference(
        dto().author(List.of(reference("dr-1", null))).build());

    verifyNoInteractions(
        carePartyService,
        terminologyCodeService,
        documentReferenceRepository,
        binaryResourceService);
  }

  private FluentQuery stubSearch(PagedList<DocumentReferenceListView> results) {
    return BlazeTestSupport.stubSearch(
        builderFactory,
        entityManager,
        entityViewManager,
        DocumentReference.class,
        "documentReference",
        results);
  }

  private FluentQuery stubSearch() {
    return stubSearch(new TestPagedList<>(List.of(), 1, 10, 0));
  }

  @Test
  void searchDocumentReferences_noFilters_scopesToPatientPagesAndSortsMostRecentFirst() {
    DocumentReferenceListView view = mock(DocumentReferenceListView.class);
    FluentQuery query = stubSearch(new TestPagedList<>(List.of(view), 3, 10, 21));

    PagedResponse<DocumentReferenceListView> result =
        documentReferenceService.searchDocumentReferences(
            DocumentReferenceSearchRequest.builder()
                .patientPk(PATIENT_PK)
                .searchText("  ")
                .statuses(List.of())
                .page(3)
                .build());

    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(new PagedResponse<>(List.of(view), 3, 10, 1, 21L, 3));
    verify(query.criteria()).innerJoin("documentReference.patient", "patient");
    verify(query.criteria()).where("patient.pk");
    verify(query.restriction()).eq(PATIENT_PK);
    verify(query.viewQuery()).page(20, 10);
    verify(query.restriction(), never()).like();
    verify(query.restriction(), never()).in(any(Collection.class));
    verify(query.restriction(), never()).ge(any());
    verify(query.restriction(), never()).le(any());
    query.assertSorters(
        sorters("documentDate", Sorters.descending(false), "pk", Sorters.ascending()));
  }

  @Test
  void searchDocumentReferences_searchText_matchesRecordedTextOrFirstCodeDisplay() {
    FluentQuery query = stubSearch();

    documentReferenceService.searchDocumentReferences(
        DocumentReferenceSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .searchText(" DISCHARGE Summary ")
            .build());

    verify(query.criteria()).whereOr();
    verify(query.whereOr()).where("LOWER(documentReference.recordedText)");
    verify(query.whereOr()).whereSubquery();
    verify(query.subqueryInitiator()).from(DocumentReferenceCode.class, "searchCode");
    verify(query.subquery()).select("MIN(LOWER(searchCode.terminologyCode.display))");
    verify(query.subquery()).where("searchCode.documentReference");
    verify(query.restriction()).eqExpression("documentReference");
    verify(query.subquery()).end();
    verify(query.restriction(), times(2)).like();
    verify(query.like(), times(2)).value("%discharge summary%");
    verify(query.escape(), times(2)).escape(SearchUtils.LIKE_ESCAPE);
    verify(query.whereOr()).endOr();
  }

  @Test
  void searchDocumentReferences_filters_appliesStatusesAndDocumentDateRange() {
    FluentQuery query = stubSearch();
    List<DocumentReferenceStatus> statuses =
        List.of(DocumentReferenceStatus.CURRENT, DocumentReferenceStatus.SUPERSEDED);

    documentReferenceService.searchDocumentReferences(
        DocumentReferenceSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .statuses(statuses)
            .documentDateFrom(utc(2024, 1, 1))
            .documentDateTo(utc(2024, 12, 31))
            .build());

    verify(query.criteria()).where("documentReference.status");
    verify(query.restriction()).in(statuses);
    verify(query.criteria(), times(2)).where("documentReference.documentDate");
    verify(query.restriction()).ge(utc(2024, 1, 1));
    verify(query.restriction()).le(utc(2024, 12, 31));
  }

  @Test
  void searchDocumentReferences_sortOrders_sortsInRequestOrderWithPkLast() {
    FluentQuery query = stubSearch();

    documentReferenceService.searchDocumentReferences(
        DocumentReferenceSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .sortOrders(List.of(sort(DocumentReferenceSort.DOCUMENT_DATE, ASC, NULLS_LAST)))
            .build());

    query.assertSorters(
        sorters("documentDate", Sorters.sorter(true, false), "pk", Sorters.ascending()));
  }
}
