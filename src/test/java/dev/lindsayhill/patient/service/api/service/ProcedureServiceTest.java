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
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_FIRST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.ASC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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
import dev.lindsayhill.patient.service.api.controller.dto.ProcedureView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ProcedureSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.ProcedureSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirPeriodDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirProcedureDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirProcedureDto.FhirProcedurePerformerDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.Procedure;
import dev.lindsayhill.patient.service.api.model.entity.ProcedureCode;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.ProcedureStatus;
import dev.lindsayhill.patient.service.api.repository.jpa.ProcedureRepository;
import dev.lindsayhill.patient.service.api.util.SearchUtils;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProcedureServiceTest {

  @Mock private ProcedureRepository procedureRepository;
  @Mock private PatientService patientService;
  @Mock private CarePartyService carePartyService;
  @Mock private TerminologyCodeService terminologyCodeService;

  @Mock private EntityManager entityManager;
  @Mock private EntityViewManager entityViewManager;
  @Mock private CriteriaBuilderFactory builderFactory;

  @InjectMocks private ProcedureService procedureService;

  @Captor private ArgumentCaptor<String> patientIdCaptor;

  @Captor private ArgumentCaptor<Long> patientPkCaptor;

  @Captor private ArgumentCaptor<String> idCaptor;

  @Captor private ArgumentCaptor<Procedure> procedureCaptor;
  @Captor private ArgumentCaptor<CareParty> carePartyCaptor;
  @Captor private ArgumentCaptor<TerminologyCode> codeCaptor;

  private final Patient patient = patient();
  private final CareParty performer = careParty("Practitioner", "dr-1", "Dr One");
  private final TerminologyCode appendectomy = savedCode(41L, SNOMED, "80146002", "Appendectomy");
  private final TerminologyCode biopsy = savedCode(42L, SNOMED, "86273004", "Biopsy");

  private static FhirProcedureDto.FhirProcedureDtoBuilder dto(String performerReference) {
    return FhirProcedureDto.builder()
        .id("pr1")
        .status(ProcedureStatus.COMPLETED)
        .code(concept("Appendix removal", coding("80146002", "Appendectomy")))
        .subject(subject())
        .performer(
            List.of(
                FhirProcedurePerformerDto.builder()
                    .actor(reference(performerReference, "Dr One"))
                    .build()));
  }

  @Test
  void processProcedure_new_savesWithPeriodPerformerAndCodes() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(performer);
    when(terminologyCodeService.findOrCreate(any())).thenAnswer(findOrCreateFrom(appendectomy));

    procedureService.processProcedure(
        dto("Practitioner/dr-1")
            .performedPeriod(
                FhirPeriodDto.builder().start(utc(2024, 4, 1)).end(utc(2024, 4, 2)).build())
            .build());

    Procedure expected =
        Procedure.builder()
            .patient(patient)
            .performer(performer)
            .procedureId("pr1")
            .status(ProcedureStatus.COMPLETED)
            .recordedText("Appendix removal")
            .performedPeriodStart(utc(2024, 4, 1))
            .performedPeriodEnd(utc(2024, 4, 2))
            .build();
    expected.addCode(appendectomy);

    verify(patientService).findByPatientId(patientIdCaptor.capture());

    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);

    verify(procedureRepository)
        .findByPatientPkAndProcedureId(patientPkCaptor.capture(), idCaptor.capture());

    assertThat(patientPkCaptor.getValue()).isEqualTo(PATIENT_PK);

    assertThat(idCaptor.getValue()).isEqualTo("pr1");
    verify(procedureRepository).save(procedureCaptor.capture());
    assertThat(procedureCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);

    verify(carePartyService).findOrCreate(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue()).usingRecursiveComparison().isEqualTo(performer);

    verify(terminologyCodeService).findOrCreate(codeCaptor.capture());
    assertThat(codeCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(code(SNOMED, "80146002", "Appendectomy"));
  }

  @Test
  void processProcedure_existing_updatesFieldsAndSyncsCodes() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(appendectomy, biopsy));
    Procedure existing =
        Procedure.builder()
            .pk(8L)
            .patient(patient)
            .performer(performer)
            .procedureId("pr1")
            .status(ProcedureStatus.IN_PROGRESS)
            .recordedText("Old")
            .performedPeriodStart(utc(2024, 4, 1))
            .build();
    existing.addCode(biopsy);
    existing.addCode(appendectomy);
    when(procedureRepository.findByPatientPkAndProcedureId(PATIENT_PK, "pr1")).thenReturn(existing);

    // Blank text falls back to the coding display; no performer clears it
    procedureService.processProcedure(
        dto("Practitioner/dr-1")
            .code(concept(null, coding("80146002", "Appendectomy")))
            .performer(null)
            .performedDateTime(utc(2024, 4, 3))
            .build());

    // biopsy is removed, appendectomy is kept
    Procedure expected =
        Procedure.builder()
            .pk(8L)
            .patient(patient)
            .procedureId("pr1")
            .status(ProcedureStatus.COMPLETED)
            .recordedText("Appendectomy")
            .performedDateTime(utc(2024, 4, 3))
            .build();
    expected.addCode(appendectomy);

    verify(procedureRepository).save(procedureCaptor.capture());
    assertThat(procedureCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);
    verifyNoInteractions(carePartyService);
  }

  @Test
  void processProcedure_patientNotFound_skips() {
    procedureService.processProcedure(dto("Practitioner/dr-1").build());

    verify(patientService).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(procedureRepository, never()).save(any());
    verifyNoInteractions(carePartyService, terminologyCodeService);
  }

  @Test
  void processProcedure_invalidPerformerReference_skips() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    procedureService.processProcedure(dto("dr-1").build());

    verifyNoInteractions(carePartyService, terminologyCodeService, procedureRepository);
  }

  private FluentQuery stubSearch(PagedList<ProcedureView> results) {
    return BlazeTestSupport.stubSearch(
        builderFactory, entityManager, entityViewManager, Procedure.class, "procedure", results);
  }

  private FluentQuery stubSearch() {
    return stubSearch(new TestPagedList<>(List.of(), 1, 10, 0));
  }

  @Test
  void searchProcedures_noFilters_scopesToPatientPagesAndSortsMostRecentFirst() {
    ProcedureView view = mock(ProcedureView.class);
    FluentQuery query = stubSearch(new TestPagedList<>(List.of(view), 3, 10, 21));

    PagedResponse<ProcedureView> result =
        procedureService.searchProcedures(
            ProcedureSearchRequest.builder()
                .patientPk(PATIENT_PK)
                .searchText("  ")
                .page(3)
                .build());

    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(new PagedResponse<>(List.of(view), 3, 10, 1, 21L, 3));
    verify(query.criteria()).innerJoin("procedure.patient", "patient");
    verify(query.criteria()).where("patient.pk");
    verify(query.restriction()).eq(PATIENT_PK);
    verify(query.viewQuery()).page(20, 10);
    verify(query.criteria(), never()).whereOr();
    verify(query.restriction(), never()).ge(any());
    verify(query.restriction(), never()).le(any());
    query.assertSorters(
        sorters("performedDateTime", Sorters.descending(false), "pk", Sorters.ascending()));
  }

  @Test
  void searchProcedures_searchText_matchesRecordedTextOrFirstCodeDisplay() {
    FluentQuery query = stubSearch();

    procedureService.searchProcedures(
        ProcedureSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .searchText(" APPENDECTOMY ")
            .build());

    verify(query.criteria()).whereOr();
    verify(query.whereOr()).where("LOWER(procedure.recordedText)");
    verify(query.whereOr()).whereSubquery();
    verify(query.subqueryInitiator()).from(ProcedureCode.class, "searchCode");
    verify(query.subquery()).select("MIN(LOWER(searchCode.terminologyCode.display))");
    verify(query.subquery()).where("searchCode.procedure");
    verify(query.restriction()).eqExpression("procedure");
    verify(query.subquery()).end();
    verify(query.restriction(), times(2)).like();
    verify(query.like(), times(2)).value("%appendectomy%");
    verify(query.escape(), times(2)).escape(SearchUtils.LIKE_ESCAPE);
    verify(query.whereOr()).endOr();
  }

  @Test
  void searchProcedures_filters_appliesPerformedDateTimeRange() {
    FluentQuery query = stubSearch();

    procedureService.searchProcedures(
        ProcedureSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .performedDateTimeFrom(utc(2024, 1, 1))
            .performedDateTimeTo(utc(2024, 12, 31))
            .build());

    verify(query.criteria(), times(2)).where("procedure.performedDateTime");
    verify(query.restriction()).ge(utc(2024, 1, 1));
    verify(query.restriction()).le(utc(2024, 12, 31));
  }

  @Test
  void searchProcedures_sortOrders_sortsInRequestOrderWithPkLast() {
    FluentQuery query = stubSearch();

    procedureService.searchProcedures(
        ProcedureSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .sortOrders(List.of(sort(ProcedureSort.PERFORMED_DATE_TIME, ASC, NULLS_FIRST)))
            .build());

    query.assertSorters(
        sorters("performedDateTime", Sorters.sorter(true, true), "pk", Sorters.ascending()));
  }
}
