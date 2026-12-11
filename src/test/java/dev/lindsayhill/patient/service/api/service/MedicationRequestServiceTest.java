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
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_LAST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.ASC;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.DESC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
import dev.lindsayhill.patient.service.api.controller.dto.MedicationRequestListView;
import dev.lindsayhill.patient.service.api.controller.dto.MedicationRequestView;
import dev.lindsayhill.patient.service.api.controller.dto.request.MedicationRequestSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.MedicationRequestUpdateRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.MedicationRequestSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirMedicationRequestDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.MedicationRequest;
import dev.lindsayhill.patient.service.api.model.entity.MedicationRequestCode;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.entity.json.MedicalRequestDosageInstruction;
import dev.lindsayhill.patient.service.api.model.enums.MedicationRequestStatus;
import dev.lindsayhill.patient.service.api.repository.blaze.MedicationRequestViewRepository;
import dev.lindsayhill.patient.service.api.repository.jpa.MedicationRequestRepository;
import dev.lindsayhill.patient.service.api.util.SearchUtils;
import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@ExtendWith(MockitoExtension.class)
class MedicationRequestServiceTest {

  @Mock private MedicationRequestRepository medicationRequestRepository;
  @Mock private PatientService patientService;
  @Mock private CarePartyService carePartyService;
  @Mock private TerminologyCodeService terminologyCodeService;
  @Mock private MedicationRequestViewRepository medicationRequestViewRepository;
  @Mock private EntityManager entityManager;
  @Mock private EntityViewManager entityViewManager;
  @Mock private CriteriaBuilderFactory builderFactory;

  @InjectMocks private MedicationRequestService medicationRequestService;

  @Captor private ArgumentCaptor<String> patientIdCaptor;

  @Captor private ArgumentCaptor<Long> patientPkCaptor;

  @Captor private ArgumentCaptor<String> idCaptor;

  @Captor private ArgumentCaptor<MedicationRequest> medicationRequestCaptor;
  @Captor private ArgumentCaptor<CareParty> carePartyCaptor;
  @Captor private ArgumentCaptor<TerminologyCode> codeCaptor;

  private final Patient patient = patient();
  private final CareParty requester = careParty("Practitioner", "dr-1", "Dr One");
  private final TerminologyCode metformin = savedCode(21L, SNOMED, "109081006", "Metformin");
  private final TerminologyCode insulin = savedCode(22L, SNOMED, "67866001", "Insulin");
  private final List<MedicalRequestDosageInstruction> dosage =
      List.of(MedicalRequestDosageInstruction.builder().text("Once daily").build());

  private FhirMedicationRequestDto dto(
      FhirCodingExtendedOptionalTextDto medication, String requesterReference) {
    return FhirMedicationRequestDto.builder()
        .id("m1")
        .status(MedicationRequestStatus.ACTIVE)
        .intent("order")
        .medicationCodeableConcept(medication)
        .subject(subject())
        .authoredOn(utc(2024, 2, 1))
        .requester(requesterReference == null ? null : reference(requesterReference, "Dr One"))
        .dosageInstruction(dosage)
        .build();
  }

  private MedicationRequest.MedicationRequestBuilder<?, ?> expectedBuilder() {
    return MedicationRequest.builder()
        .patient(patient)
        .medicationRequestId("m1")
        .status(MedicationRequestStatus.ACTIVE)
        .intent("order")
        .authoredOn(utc(2024, 2, 1))
        .dosageInstructions(dosage);
  }

  @Test
  void processMedicationRequest_new_savesWithRequesterAndCodes() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(requester);
    when(terminologyCodeService.findOrCreate(any())).thenAnswer(findOrCreateFrom(metformin));

    medicationRequestService.processMedicationRequest(
        dto(concept("Metformin 500 mg", coding("109081006", "Metformin")), "Practitioner/dr-1"));

    MedicationRequest expected =
        expectedBuilder().recordedText("Metformin 500 mg").requester(requester).build();
    expected.addCode(metformin);

    verify(patientService).findByPatientId(patientIdCaptor.capture());

    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);

    verify(medicationRequestRepository)
        .findByPatientPkAndMedicationRequestId(patientPkCaptor.capture(), idCaptor.capture());

    assertThat(patientPkCaptor.getValue()).isEqualTo(PATIENT_PK);

    assertThat(idCaptor.getValue()).isEqualTo("m1");
    verify(medicationRequestRepository).save(medicationRequestCaptor.capture());
    assertThat(medicationRequestCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);

    verify(carePartyService).findOrCreate(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue()).usingRecursiveComparison().isEqualTo(requester);

    verify(terminologyCodeService).findOrCreate(codeCaptor.capture());
    assertThat(codeCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(code(SNOMED, "109081006", "Metformin"));
  }

  @Test
  void processMedicationRequest_newWithoutTextOrRequester_usesCodingDisplay() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(terminologyCodeService.findOrCreate(any())).thenAnswer(findOrCreateFrom(metformin));

    medicationRequestService.processMedicationRequest(
        dto(concept(" ", coding("109081006", "Metformin")), null));

    MedicationRequest expected = expectedBuilder().recordedText("Metformin").build();
    expected.addCode(metformin);

    verify(medicationRequestRepository).save(medicationRequestCaptor.capture());
    assertThat(medicationRequestCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);
    verifyNoInteractions(carePartyService);
  }

  @Test
  void processMedicationRequest_existing_updatesFieldsAndSyncsCodes() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(requester);
    when(terminologyCodeService.findOrCreate(any()))
        .thenAnswer(findOrCreateFrom(metformin, insulin));
    MedicationRequest existing =
        MedicationRequest.builder()
            .pk(6L)
            .patient(patient)
            .medicationRequestId("m1")
            .status(MedicationRequestStatus.DRAFT)
            .intent("plan")
            .recordedText("Old")
            .authoredOn(utc(2023, 1, 1))
            .build();
    existing.addCode(insulin);
    when(medicationRequestRepository.findByPatientPkAndMedicationRequestId(PATIENT_PK, "m1"))
        .thenReturn(existing);

    medicationRequestService.processMedicationRequest(
        dto(concept("Metformin 500 mg", coding("109081006", "Metformin")), "Practitioner/dr-1"));

    // insulin is removed and metformin is added
    MedicationRequest expected =
        expectedBuilder().pk(6L).recordedText("Metformin 500 mg").requester(requester).build();
    expected.addCode(metformin);

    verify(medicationRequestRepository).save(medicationRequestCaptor.capture());
    assertThat(medicationRequestCaptor.getValue())
        .usingRecursiveComparison()
        .ignoringCollectionOrder()
        .isEqualTo(expected);
  }

  @Test
  void processMedicationRequest_patientNotFound_skips() {
    medicationRequestService.processMedicationRequest(
        dto(concept("Metformin", coding("109081006", "Metformin")), "Practitioner/dr-1"));

    verify(patientService).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(medicationRequestRepository, never()).save(any());
    verifyNoInteractions(carePartyService, terminologyCodeService);
  }

  private MedicationRequest stored(MedicationRequestStatus status) {
    return MedicationRequest.builder()
        .pk(6L)
        .patient(patient)
        .medicationRequestId("m1")
        .status(status)
        .build();
  }

  private MedicationRequestUpdateRequest updateRequest(Long patientPk) {
    return MedicationRequestUpdateRequest.builder()
        .patientPk(patientPk)
        .status(MedicationRequestStatus.STOPPED)
        .build();
  }

  @Test
  void updateMedicationRequest_statusChanged_savesNewStatus() {
    when(medicationRequestRepository.findById(6L))
        .thenReturn(Optional.of(stored(MedicationRequestStatus.ACTIVE)));
    when(patientService.findByPk(PATIENT_PK)).thenReturn(patient);
    MedicationRequestView view = mock(MedicationRequestView.class);
    when(medicationRequestViewRepository.findByPk(6L)).thenReturn(view);

    MedicationRequestView result =
        medicationRequestService.updateMedicationRequest(6L, updateRequest(PATIENT_PK));

    verify(medicationRequestRepository).saveAndFlush(medicationRequestCaptor.capture());
    assertThat(medicationRequestCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(stored(MedicationRequestStatus.STOPPED));
    assertThat(result).isSameAs(view);
  }

  @Test
  void updateMedicationRequest_sameStatus_doesNotSave() {
    when(medicationRequestRepository.findById(6L))
        .thenReturn(Optional.of(stored(MedicationRequestStatus.STOPPED)));
    when(patientService.findByPk(PATIENT_PK)).thenReturn(patient);
    MedicationRequestView view = mock(MedicationRequestView.class);
    when(medicationRequestViewRepository.findByPk(6L)).thenReturn(view);

    MedicationRequestView result =
        medicationRequestService.updateMedicationRequest(6L, updateRequest(PATIENT_PK));

    verify(medicationRequestRepository, never()).saveAndFlush(any());
    assertThat(result).isSameAs(view);
  }

  @Test
  void updateMedicationRequest_notFound_throws404() {
    assertThatThrownBy(
            () -> medicationRequestService.updateMedicationRequest(6L, updateRequest(PATIENT_PK)))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    verifyNoInteractions(patientService);
  }

  @Test
  void updateMedicationRequest_patientNotFound_throws404() {
    when(medicationRequestRepository.findById(6L))
        .thenReturn(Optional.of(stored(MedicationRequestStatus.ACTIVE)));

    assertThatThrownBy(
            () -> medicationRequestService.updateMedicationRequest(6L, updateRequest(9L)))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    verify(medicationRequestRepository, never()).saveAndFlush(any());
  }

  @Test
  void updateMedicationRequest_otherPatient_throws400() {
    when(medicationRequestRepository.findById(6L))
        .thenReturn(Optional.of(stored(MedicationRequestStatus.ACTIVE)));
    when(patientService.findByPk(9L)).thenReturn(Patient.builder().pk(9L).build());

    assertThatThrownBy(
            () -> medicationRequestService.updateMedicationRequest(6L, updateRequest(9L)))
        .isInstanceOfSatisfying(
            ResponseStatusException.class,
            ex -> assertThat(ex.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    verify(medicationRequestRepository, never()).saveAndFlush(any());
    verifyNoInteractions(medicationRequestViewRepository);
  }

  @Test
  void processMedicationRequest_invalidRequesterReference_skips() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    medicationRequestService.processMedicationRequest(
        dto(concept("Metformin", coding("109081006", "Metformin")), "dr-1"));

    verifyNoInteractions(carePartyService, terminologyCodeService, medicationRequestRepository);
  }

  private FluentQuery stubSearch(PagedList<MedicationRequestListView> results) {
    return BlazeTestSupport.stubSearch(
        builderFactory,
        entityManager,
        entityViewManager,
        MedicationRequest.class,
        "medicationRequest",
        results);
  }

  private FluentQuery stubSearch() {
    return stubSearch(new TestPagedList<>(List.of(), 1, 10, 0));
  }

  @Test
  void searchMedicationRequests_noFilters_scopesToPatientPagesAndSortsByDefault() {
    MedicationRequestListView view = mock(MedicationRequestListView.class);
    FluentQuery query = stubSearch(new TestPagedList<>(List.of(view), 3, 10, 21));

    PagedResponse<MedicationRequestListView> result =
        medicationRequestService.searchMedicationRequests(
            MedicationRequestSearchRequest.builder()
                .patientPk(PATIENT_PK)
                .searchText("  ")
                .statuses(List.of())
                .page(3)
                .pageSize(10)
                .build());

    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(new PagedResponse<>(List.of(view), 3, 10, 1, 21L, 3));
    verify(query.criteria()).innerJoin("medicationRequest.patient", "patient");
    verify(query.criteria()).where("patient.pk");
    verify(query.restriction()).eq(PATIENT_PK);
    verify(query.viewQuery()).page(20, 10);
    verify(query.criteria(), never()).whereOr();
    verify(query.restriction(), never()).in(any(Collection.class));
    verify(query.restriction(), never()).ge(any());
    verify(query.restriction(), never()).le(any());
    query.assertSorters(
        sorters("sortMedicationDisplay", Sorters.ascending(false), "pk", Sorters.ascending()));
  }

  @Test
  void searchMedicationRequests_searchText_matchesRecordedTextOrFirstMedicationDisplay() {
    FluentQuery query = stubSearch();

    medicationRequestService.searchMedicationRequests(
        MedicationRequestSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .searchText(" LISINOPRIL ")
            .build());

    verify(query.criteria()).whereOr();
    verify(query.whereOr()).where("LOWER(medicationRequest.recordedText)");
    verify(query.whereOr()).whereSubquery();
    verify(query.subqueryInitiator()).from(MedicationRequestCode.class, "searchCode");
    verify(query.subquery()).select("MIN(LOWER(searchCode.terminologyCode.display))");
    verify(query.subquery()).where("searchCode.medicationRequest");
    verify(query.restriction()).eqExpression("medicationRequest");
    verify(query.restriction(), times(2)).like();
    verify(query.like(), times(2)).value("%lisinopril%");
    verify(query.escape(), times(2)).escape(SearchUtils.LIKE_ESCAPE);
    verify(query.whereOr()).endOr();
  }

  @Test
  void searchMedicationRequests_filters_appliesStatusesAndAuthoredOnRange() {
    FluentQuery query = stubSearch();
    List<MedicationRequestStatus> statuses =
        List.of(MedicationRequestStatus.ACTIVE, MedicationRequestStatus.STOPPED);

    medicationRequestService.searchMedicationRequests(
        MedicationRequestSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .statuses(statuses)
            .authoredOnFrom(utc(2024, 1, 1))
            .authoredOnTo(utc(2024, 12, 31))
            .build());

    verify(query.criteria()).where("medicationRequest.status");
    verify(query.restriction()).in(statuses);
    verify(query.criteria(), times(2)).where("medicationRequest.authoredOn");
    verify(query.restriction()).ge(utc(2024, 1, 1));
    verify(query.restriction()).le(utc(2024, 12, 31));
  }

  @Test
  void searchMedicationRequests_sortOrders_sortsInRequestOrderWithPkLast() {
    FluentQuery query = stubSearch();

    medicationRequestService.searchMedicationRequests(
        MedicationRequestSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .sortOrders(
                List.of(
                    sort(MedicationRequestSort.AUTHORED_ON, DESC, NULLS_FIRST),
                    sort(MedicationRequestSort.MEDICATION_DISPLAY, ASC, NULLS_LAST)))
            .build());

    query.assertSorters(
        sorters(
            "authoredOn",
            Sorters.sorter(false, true),
            "sortMedicationDisplay",
            Sorters.sorter(true, false),
            "pk",
            Sorters.ascending()));
  }
}
