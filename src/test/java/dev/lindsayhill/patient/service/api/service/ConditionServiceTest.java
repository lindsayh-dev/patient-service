package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.BlazeTestSupport.sort;
import static dev.lindsayhill.patient.service.api.BlazeTestSupport.sorters;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_ID;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_PK;
import static dev.lindsayhill.patient.service.api.FhirTestData.SNOMED;
import static dev.lindsayhill.patient.service.api.FhirTestData.careParty;
import static dev.lindsayhill.patient.service.api.FhirTestData.code;
import static dev.lindsayhill.patient.service.api.FhirTestData.coding;
import static dev.lindsayhill.patient.service.api.FhirTestData.findOrCreateFrom;
import static dev.lindsayhill.patient.service.api.FhirTestData.patient;
import static dev.lindsayhill.patient.service.api.FhirTestData.reference;
import static dev.lindsayhill.patient.service.api.FhirTestData.savedCode;
import static dev.lindsayhill.patient.service.api.FhirTestData.utc;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_FIRST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_LAST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.ASC;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.DESC;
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
import dev.lindsayhill.patient.service.api.controller.dto.ConditionView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ConditionSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.ConditionSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirClinicalStatusCoding;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirClinicalStatusCodingDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirVerificationStatusCoding;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto.FhirVerificationStatusCodingDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Condition;
import dev.lindsayhill.patient.service.api.model.entity.ConditionCode;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalStatus;
import dev.lindsayhill.patient.service.api.model.enums.ConditionCodeType;
import dev.lindsayhill.patient.service.api.model.enums.VerificationStatus;
import dev.lindsayhill.patient.service.api.repository.jpa.ConditionRepository;
import dev.lindsayhill.patient.service.api.util.SearchUtils;
import jakarta.persistence.EntityManager;
import java.time.ZonedDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ConditionServiceTest {

  private static final String CLINICAL = "http://terminology.hl7.org/CodeSystem/condition-clinical";
  private static final String VERIFICATION =
      "http://terminology.hl7.org/CodeSystem/condition-ver-status";

  @Mock private ConditionRepository conditionRepository;
  @Mock private PatientService patientService;
  @Mock private CarePartyService carePartyService;
  @Mock private TerminologyCodeService terminologyCodeService;

  @Mock private EntityManager entityManager;
  @Mock private EntityViewManager entityViewManager;
  @Mock private CriteriaBuilderFactory builderFactory;

  @InjectMocks private ConditionService conditionService;

  @Captor private ArgumentCaptor<String> patientIdCaptor;

  @Captor private ArgumentCaptor<Long> patientPkCaptor;

  @Captor private ArgumentCaptor<String> idCaptor;

  @Captor private ArgumentCaptor<Condition> conditionCaptor;
  @Captor private ArgumentCaptor<CareParty> carePartyCaptor;
  @Captor private ArgumentCaptor<TerminologyCode> codeCaptor;

  private final Patient patient = patient();
  private final CareParty recorder = careParty("Practitioner", "dr-1", "Dr One");
  private final TerminologyCode diabetes = savedCode(11L, SNOMED, "44054006", "Diabetes");
  private final TerminologyCode active =
      savedCode(
          12L, CLINICAL, ClinicalStatus.ACTIVE.getValue(), ClinicalStatus.ACTIVE.getDisplay());
  private final TerminologyCode confirmed =
      savedCode(
          13L,
          VERIFICATION,
          VerificationStatus.CONFIRMED.getValue(),
          VerificationStatus.CONFIRMED.getDisplay());

  private static FhirConditionDto dto(String subject, String recorder, ZonedDateTime abatement) {
    return FhirConditionDto.builder()
        .id("c1")
        .clinicalStatus(
            FhirClinicalStatusCoding.builder()
                .coding(
                    Set.of(
                        FhirClinicalStatusCodingDto.builder()
                            .system(CLINICAL)
                            .code(ClinicalStatus.ACTIVE)
                            .build()))
                .build())
        .verificationStatus(
            FhirVerificationStatusCoding.builder()
                .coding(
                    Set.of(
                        FhirVerificationStatusCodingDto.builder()
                            .system(VERIFICATION)
                            .code(VerificationStatus.CONFIRMED)
                            .build()))
                .build())
        .code(
            FhirCodingExtendedDto.builder()
                .text("Type 2 diabetes")
                .coding(Set.of(coding("44054006", "Diabetes")))
                .build())
        .subject(reference(subject, null))
        .recorder(reference(recorder, "Dr One"))
        .onsetDateTime(utc(2020, 1, 1))
        .abatementDateTime(abatement)
        .build();
  }

  private void stubPatientAndRecorder() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(recorder);
  }

  @Test
  void processCondition_new_savesConditionWithTypedCodes() {
    stubPatientAndRecorder();
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(diabetes, active, confirmed));

    conditionService.processCondition(dto("Patient/p1", "Practitioner/dr-1", null));

    Condition expected =
        Condition.builder()
            .patient(patient)
            .recorder(recorder)
            .conditionId("c1")
            .onsetDateTime(utc(2020, 1, 1))
            .recordedText("Type 2 diabetes")
            .build();
    expected.addCode(diabetes, ConditionCodeType.CONDITION_CODE);
    expected.addCode(active, ConditionCodeType.CLINICAL_STATUS);
    expected.addCode(confirmed, ConditionCodeType.VERIFICATION_STATUS);

    verify(patientService).findByPatientId(patientIdCaptor.capture());

    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);

    verify(conditionRepository)
        .findByPatientPkAndConditionId(patientPkCaptor.capture(), idCaptor.capture());

    assertThat(patientPkCaptor.getValue()).isEqualTo(PATIENT_PK);

    assertThat(idCaptor.getValue()).isEqualTo("c1");
    verify(conditionRepository).save(conditionCaptor.capture());
    assertThat(conditionCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);

    verify(carePartyService).findOrCreate(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue()).usingRecursiveComparison().isEqualTo(recorder);

    verify(terminologyCodeService, times(3)).findOrCreate(codeCaptor.capture());
    assertThat(codeCaptor.getAllValues())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(
            List.of(
                code(SNOMED, "44054006", "Diabetes"),
                code(
                    CLINICAL, ClinicalStatus.ACTIVE.getValue(), ClinicalStatus.ACTIVE.getDisplay()),
                code(
                    VERIFICATION,
                    VerificationStatus.CONFIRMED.getValue(),
                    VerificationStatus.CONFIRMED.getDisplay())));
  }

  private Condition existingCondition() {
    return Condition.builder()
        .pk(5L)
        .patient(patient)
        .recorder(recorder)
        .conditionId("c1")
        .onsetDateTime(utc(2020, 1, 1))
        .recordedText("Type 2 diabetes")
        .build();
  }

  private Condition expectedUpdated() {
    Condition expected = existingCondition();
    expected.setAbatementDateTime(utc(2024, 6, 1));
    expected.addCode(diabetes, ConditionCodeType.CONDITION_CODE);
    expected.addCode(active, ConditionCodeType.CLINICAL_STATUS);
    expected.addCode(confirmed, ConditionCodeType.VERIFICATION_STATUS);
    return expected;
  }

  private void assertSaved(Condition expected) {
    verify(conditionRepository).save(conditionCaptor.capture());
    assertThat(conditionCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);
  }

  @Test
  void processCondition_existing_updatesAbatementAndSyncsCodes() {
    stubPatientAndRecorder();
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(diabetes, active, confirmed));
    TerminologyCode stale = savedCode(14L, SNOMED, "73211009", "Diabetes mellitus");
    Condition existing = existingCondition();
    existing.addCode(stale, ConditionCodeType.CONDITION_CODE);
    existing.addCode(diabetes, ConditionCodeType.CONDITION_CODE);
    existing.addCode(confirmed, ConditionCodeType.CLINICAL_STATUS);
    when(conditionRepository.findByPatientPkAndConditionId(PATIENT_PK, "c1")).thenReturn(existing);

    conditionService.processCondition(dto("Patient/p1", "Practitioner/dr-1", utc(2024, 6, 1)));

    // stale is removed, diabetes is kept, the clinical status is replaced with active,
    // and confirmed is added again as the verification status
    assertSaved(expectedUpdated());
    verify(conditionRepository).flush();
  }

  @Test
  void processCondition_existingStatusChanged_replacesStatusCode() {
    stubPatientAndRecorder();
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(diabetes, active, confirmed));
    TerminologyCode resolved =
        savedCode(
            15L,
            CLINICAL,
            ClinicalStatus.RESOLVED.getValue(),
            ClinicalStatus.RESOLVED.getDisplay());
    Condition existing = existingCondition();
    existing.addCode(diabetes, ConditionCodeType.CONDITION_CODE);
    existing.addCode(resolved, ConditionCodeType.CLINICAL_STATUS);
    existing.addCode(confirmed, ConditionCodeType.VERIFICATION_STATUS);
    ConditionCode keptDiabetes = codeRow(existing, diabetes);
    ConditionCode keptConfirmed = codeRow(existing, confirmed);
    when(conditionRepository.findByPatientPkAndConditionId(PATIENT_PK, "c1")).thenReturn(existing);

    conditionService.processCondition(dto("Patient/p1", "Practitioner/dr-1", utc(2024, 6, 1)));

    assertSaved(expectedUpdated());
    verify(conditionRepository).flush();
    assertThat(existing.getCodes()).contains(keptDiabetes, keptConfirmed);
  }

  @Test
  void processCondition_existingVerificationStatusChanged_replacesOnlyVerificationStatus() {
    stubPatientAndRecorder();
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(diabetes, active, confirmed));
    TerminologyCode provisional =
        savedCode(
            16L,
            VERIFICATION,
            VerificationStatus.PROVISIONAL.getValue(),
            VerificationStatus.PROVISIONAL.getDisplay());
    Condition existing = existingCondition();
    existing.addCode(diabetes, ConditionCodeType.CONDITION_CODE);
    existing.addCode(active, ConditionCodeType.CLINICAL_STATUS);
    existing.addCode(provisional, ConditionCodeType.VERIFICATION_STATUS);
    ConditionCode keptActive = codeRow(existing, active);
    when(conditionRepository.findByPatientPkAndConditionId(PATIENT_PK, "c1")).thenReturn(existing);

    conditionService.processCondition(dto("Patient/p1", "Practitioner/dr-1", utc(2024, 6, 1)));

    assertSaved(expectedUpdated());
    verify(conditionRepository).flush();
    assertThat(existing.getCodes()).contains(keptActive);
  }

  @Test
  void processCondition_existingCodesUnchanged_keepsRowsWithoutFlush() {
    stubPatientAndRecorder();
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(diabetes, active, confirmed));
    Condition existing = existingCondition();
    existing.addCode(diabetes, ConditionCodeType.CONDITION_CODE);
    existing.addCode(active, ConditionCodeType.CLINICAL_STATUS);
    existing.addCode(confirmed, ConditionCodeType.VERIFICATION_STATUS);
    Set<ConditionCode> rows = Set.copyOf(existing.getCodes());
    when(conditionRepository.findByPatientPkAndConditionId(PATIENT_PK, "c1")).thenReturn(existing);

    conditionService.processCondition(dto("Patient/p1", "Practitioner/dr-1", utc(2024, 6, 1)));

    assertSaved(expectedUpdated());
    verify(conditionRepository, never()).flush();
    assertThat(existing.getCodes()).containsExactlyInAnyOrderElementsOf(rows);
  }

  private static ConditionCode codeRow(Condition condition, TerminologyCode terminologyCode) {
    return condition.getCodes().stream()
        .filter(code -> code.getTerminologyCode() == terminologyCode)
        .findFirst()
        .orElseThrow();
  }

  @Test
  void processCondition_patientNotFound_skips() {
    conditionService.processCondition(dto("Patient/p1", "Practitioner/dr-1", null));

    verify(patientService).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(conditionRepository, never()).save(any());
    verifyNoInteractions(carePartyService, terminologyCodeService);
  }

  @Test
  void processCondition_invalidSubjectReference_skips() {
    conditionService.processCondition(dto("p1", "Practitioner/dr-1", null));

    verifyNoInteractions(
        patientService, carePartyService, terminologyCodeService, conditionRepository);
  }

  @Test
  void processCondition_invalidRecorderReference_skips() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    conditionService.processCondition(dto("Patient/p1", "dr-1", null));

    verifyNoInteractions(carePartyService, terminologyCodeService, conditionRepository);
  }

  private FluentQuery stubSearch(PagedList<ConditionView> results) {
    return BlazeTestSupport.stubSearch(
        builderFactory, entityManager, entityViewManager, Condition.class, "condition", results);
  }

  private FluentQuery stubSearch() {
    return stubSearch(new TestPagedList<>(List.of(), 1, 10, 0));
  }

  @Test
  void searchConditions_noFilters_scopesToPatientWithDisplayableCodePagesAndSortsByDefault() {
    ConditionView view = mock(ConditionView.class);
    FluentQuery query = stubSearch(new TestPagedList<>(List.of(view), 3, 10, 21));

    PagedResponse<ConditionView> result =
        conditionService.searchConditions(
            ConditionSearchRequest.builder()
                .patientPk(PATIENT_PK)
                .searchText("  ")
                .clinicalStatuses(List.of())
                .verificationStatuses(List.of())
                .page(3)
                .build());

    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(new PagedResponse<>(List.of(view), 3, 10, 1, 21L, 3));
    verify(query.criteria()).innerJoin("condition.patient", "patient");
    verify(query.criteria()).leftJoin("condition.recorder", "recorder");
    verify(query.criteria()).where("patient.pk");
    verify(query.restriction()).eq(PATIENT_PK);
    // Only conditions with a non-blank condition code display
    verify(query.criteria()).whereExists();
    verify(query.subqueryInitiator()).from(ConditionCode.class, "conditionCode");
    verify(query.subquery()).where("conditionCode.condition");
    verify(query.restriction()).eqExpression("condition");
    verify(query.subquery()).where("conditionCode.conditionCodeType");
    verify(query.restriction()).eq(ConditionCodeType.CONDITION_CODE);
    verify(query.subquery()).whereExpression("TRIM(conditionCode.terminologyCode.display) <> ''");
    verify(query.subquery()).end();
    verify(query.viewQuery()).page(20, 10);
    verify(query.criteria(), never()).whereOr();
    verify(query.restriction(), never()).in(any(Collection.class));
    verify(query.restriction(), never()).ge(any());
    verify(query.restriction(), never()).le(any());
    query.assertSorters(
        sorters("conditionName", Sorters.ascending(false), "pk", Sorters.ascending()));
  }

  @Test
  void searchConditions_searchText_matchesRecorderRecordedTextOrConditionCode() {
    FluentQuery query = stubSearch();

    conditionService.searchConditions(
        ConditionSearchRequest.builder().patientPk(PATIENT_PK).searchText("HYPERTENSION").build());

    verify(query.criteria()).whereOr();
    verify(query.whereOr()).where("LOWER(recorder.display)");
    verify(query.whereOr()).where("LOWER(condition.recordedText)");
    // The displayable condition code filter, then the code search
    verify(query.whereOr(), times(2)).whereExists();
    verify(query.subqueryInitiator()).from(ConditionCode.class, "searchCode");
    verify(query.subquery()).where("searchCode.condition");
    verify(query.subquery()).where("searchCode.conditionCodeType");
    verify(query.restriction(), times(2)).eq(ConditionCodeType.CONDITION_CODE);
    verify(query.subquery()).where("LOWER(searchCode.terminologyCode.display)");
    verify(query.restriction(), times(3)).like();
    verify(query.like(), times(3)).value("%hypertension%");
    verify(query.escape(), times(3)).escape(SearchUtils.LIKE_ESCAPE);
    verify(query.whereOr()).endOr();
  }

  @Test
  void searchConditions_statusFilters_matchStatusCodesByValue() {
    FluentQuery query = stubSearch();

    conditionService.searchConditions(
        ConditionSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .clinicalStatuses(List.of(ClinicalStatus.ACTIVE, ClinicalStatus.RECURRENCE))
            .verificationStatuses(List.of(VerificationStatus.CONFIRMED))
            .build());

    verify(query.subqueryInitiator()).from(ConditionCode.class, "clinicalStatusCode");
    verify(query.restriction()).eq(ConditionCodeType.CLINICAL_STATUS);
    verify(query.subquery()).where("clinicalStatusCode.terminologyCode.code");
    verify(query.restriction()).in(Set.of("active", "recurrence"));
    verify(query.subqueryInitiator()).from(ConditionCode.class, "verificationStatusCode");
    verify(query.restriction()).eq(ConditionCodeType.VERIFICATION_STATUS);
    verify(query.subquery()).where("verificationStatusCode.terminologyCode.code");
    verify(query.restriction()).in(Set.of("confirmed"));
  }

  @Test
  void searchConditions_dateFilters_appliesOnsetAndAbatementRanges() {
    FluentQuery query = stubSearch();

    conditionService.searchConditions(
        ConditionSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .onsetDateTimeFrom(utc(2020, 1, 1))
            .onsetDateTimeTo(utc(2020, 12, 31))
            .abatementDateTimeFrom(utc(2021, 1, 1))
            .abatementDateTimeTo(utc(2021, 12, 31))
            .build());

    verify(query.criteria(), times(2)).where("condition.onsetDateTime");
    verify(query.restriction()).ge(utc(2020, 1, 1));
    verify(query.restriction()).le(utc(2020, 12, 31));
    verify(query.criteria(), times(2)).where("condition.abatementDateTime");
    verify(query.restriction()).ge(utc(2021, 1, 1));
    verify(query.restriction()).le(utc(2021, 12, 31));
  }

  @Test
  void searchConditions_sortOrders_sortsInRequestOrderWithPkLast() {
    FluentQuery query = stubSearch();

    conditionService.searchConditions(
        ConditionSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .sortOrders(
                List.of(
                    sort(ConditionSort.ONSET_DATE, DESC, NULLS_FIRST),
                    sort(ConditionSort.CONDITION_NAME, ASC, NULLS_LAST),
                    sort(ConditionSort.ABATEMENT_DATE, ASC, NULLS_FIRST)))
            .build());

    query.assertSorters(
        sorters(
            "onsetDateTime",
            Sorters.sorter(false, true),
            "conditionName",
            Sorters.sorter(true, false),
            "abatementDateTime",
            Sorters.sorter(true, true),
            "pk",
            Sorters.ascending()));
  }
}
