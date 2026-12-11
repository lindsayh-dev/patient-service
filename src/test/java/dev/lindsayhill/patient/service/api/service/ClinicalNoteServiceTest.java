package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.BlazeTestSupport.sort;
import static dev.lindsayhill.patient.service.api.BlazeTestSupport.sorters;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_ID;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_PK;
import static dev.lindsayhill.patient.service.api.FhirTestData.careParty;
import static dev.lindsayhill.patient.service.api.FhirTestData.patient;
import static dev.lindsayhill.patient.service.api.FhirTestData.reference;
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
import dev.lindsayhill.patient.service.api.controller.dto.ClinicalNoteListView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ClinicalNoteSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.ClinicalNoteSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirClinicalNoteDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.ClinicalNote;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalNoteStatus;
import dev.lindsayhill.patient.service.api.repository.jpa.ClinicalNoteRepository;
import dev.lindsayhill.patient.service.api.util.SearchUtils;
import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ClinicalNoteServiceTest {

  @Mock private ClinicalNoteRepository clinicalNoteRepository;
  @Mock private PatientService patientService;
  @Mock private CarePartyService carePartyService;

  @Mock private EntityManager entityManager;
  @Mock private EntityViewManager entityViewManager;
  @Mock private CriteriaBuilderFactory builderFactory;

  @InjectMocks private ClinicalNoteService clinicalNoteService;

  @Captor private ArgumentCaptor<String> patientIdCaptor;

  @Captor private ArgumentCaptor<Long> patientPkCaptor;

  @Captor private ArgumentCaptor<String> idCaptor;

  @Captor private ArgumentCaptor<ClinicalNote> clinicalNoteCaptor;
  @Captor private ArgumentCaptor<CareParty> carePartyCaptor;

  private final Patient patient = patient();
  private final CareParty author = careParty("Practitioner", "dr-1", "Dr One");

  private static FhirClinicalNoteDto dto(String authorReference) {
    return FhirClinicalNoteDto.builder()
        .id("n1")
        .status(ClinicalNoteStatus.FINAL)
        .subject(subject())
        .author(authorReference == null ? null : reference(authorReference, "Dr One"))
        .date(utc(2024, 5, 1))
        .content("Patient is doing well.")
        .build();
  }

  private ClinicalNote.ClinicalNoteBuilder<?, ?> expectedBuilder() {
    return ClinicalNote.builder()
        .patient(patient)
        .clinicalNoteId("n1")
        .status(ClinicalNoteStatus.FINAL)
        .noteDate(utc(2024, 5, 1))
        .content("Patient is doing well.");
  }

  @Test
  void processClinicalNote_new_savesWithAuthor() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(author);

    clinicalNoteService.processClinicalNote(dto("Practitioner/dr-1"));

    verify(patientService).findByPatientId(patientIdCaptor.capture());

    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);

    verify(clinicalNoteRepository)
        .findByPatientPkAndClinicalNoteId(patientPkCaptor.capture(), idCaptor.capture());

    assertThat(patientPkCaptor.getValue()).isEqualTo(PATIENT_PK);

    assertThat(idCaptor.getValue()).isEqualTo("n1");
    verify(clinicalNoteRepository).save(clinicalNoteCaptor.capture());
    assertThat(clinicalNoteCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(expectedBuilder().author(author).build());

    verify(carePartyService).findOrCreate(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue()).usingRecursiveComparison().isEqualTo(author);
  }

  @Test
  void processClinicalNote_newWithoutAuthor_savesWithoutAuthor() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    clinicalNoteService.processClinicalNote(dto(null));

    verify(clinicalNoteRepository).save(clinicalNoteCaptor.capture());
    assertThat(clinicalNoteCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(expectedBuilder().build());
    verifyNoInteractions(carePartyService);
  }

  @Test
  void processClinicalNote_existing_updatesFields() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);
    when(carePartyService.findOrCreate(any())).thenReturn(author);
    ClinicalNote existing =
        ClinicalNote.builder()
            .pk(9L)
            .patient(patient)
            .clinicalNoteId("n1")
            .status(ClinicalNoteStatus.PRELIMINARY)
            .noteDate(utc(2024, 4, 1))
            .content("Draft")
            .build();
    when(clinicalNoteRepository.findByPatientPkAndClinicalNoteId(PATIENT_PK, "n1"))
        .thenReturn(existing);

    clinicalNoteService.processClinicalNote(dto("Practitioner/dr-1"));

    verify(clinicalNoteRepository).save(clinicalNoteCaptor.capture());
    assertThat(clinicalNoteCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(expectedBuilder().pk(9L).author(author).build());
  }

  @Test
  void processClinicalNote_patientNotFound_skips() {
    clinicalNoteService.processClinicalNote(dto("Practitioner/dr-1"));

    verify(patientService).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(clinicalNoteRepository, never()).save(any());
    verifyNoInteractions(carePartyService);
  }

  @Test
  void processClinicalNote_invalidAuthorReference_skips() {
    when(patientService.findByPatientId(PATIENT_ID)).thenReturn(patient);

    clinicalNoteService.processClinicalNote(dto("dr-1"));

    verifyNoInteractions(carePartyService, clinicalNoteRepository);
  }

  private FluentQuery stubSearch(PagedList<ClinicalNoteListView> results) {
    return BlazeTestSupport.stubSearch(
        builderFactory,
        entityManager,
        entityViewManager,
        ClinicalNote.class,
        "clinicalNote",
        results);
  }

  private FluentQuery stubSearch() {
    return stubSearch(new TestPagedList<>(List.of(), 1, 10, 0));
  }

  @Test
  void searchClinicalNotes_noFilters_scopesToPatientPagesAndSortsMostRecentFirst() {
    ClinicalNoteListView view = mock(ClinicalNoteListView.class);
    FluentQuery query = stubSearch(new TestPagedList<>(List.of(view), 3, 10, 21));

    PagedResponse<ClinicalNoteListView> result =
        clinicalNoteService.searchClinicalNotes(
            ClinicalNoteSearchRequest.builder()
                .patientPk(PATIENT_PK)
                .searchText("  ")
                .statuses(List.of())
                .page(3)
                .build());

    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(new PagedResponse<>(List.of(view), 3, 10, 1, 21L, 3));
    verify(query.criteria()).innerJoin("clinicalNote.patient", "patient");
    verify(query.criteria()).where("patient.pk");
    verify(query.restriction()).eq(PATIENT_PK);
    verify(query.viewQuery()).page(20, 10);
    verify(query.restriction(), never()).like();
    verify(query.restriction(), never()).in(any(Collection.class));
    verify(query.restriction(), never()).ge(any());
    verify(query.restriction(), never()).le(any());
    query.assertSorters(sorters("noteDate", Sorters.descending(false), "pk", Sorters.ascending()));
  }

  @Test
  void searchClinicalNotes_searchText_matchesContentWithLikeWildcardsEscaped() {
    FluentQuery query = stubSearch();

    clinicalNoteService.searchClinicalNotes(
        ClinicalNoteSearchRequest.builder().patientPk(PATIENT_PK).searchText(" 50%_OFF ").build());

    verify(query.criteria()).where("LOWER(clinicalNote.content)");
    verify(query.restriction()).like();
    verify(query.like()).value("%50\\%\\_off%");
    verify(query.escape()).escape(SearchUtils.LIKE_ESCAPE);
    verify(query.criteria(), never()).whereOr();
  }

  @Test
  void searchClinicalNotes_filters_appliesStatusesAndNoteDateRange() {
    FluentQuery query = stubSearch();
    List<ClinicalNoteStatus> statuses =
        List.of(ClinicalNoteStatus.FINAL, ClinicalNoteStatus.AMENDED);

    clinicalNoteService.searchClinicalNotes(
        ClinicalNoteSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .statuses(statuses)
            .noteDateFrom(utc(2024, 1, 1))
            .noteDateTo(utc(2024, 12, 31))
            .build());

    verify(query.criteria()).where("clinicalNote.status");
    verify(query.restriction()).in(statuses);
    verify(query.criteria(), times(2)).where("clinicalNote.noteDate");
    verify(query.restriction()).ge(utc(2024, 1, 1));
    verify(query.restriction()).le(utc(2024, 12, 31));
  }

  @Test
  void searchClinicalNotes_sortOrders_sortsInRequestOrderWithPkLast() {
    FluentQuery query = stubSearch();

    clinicalNoteService.searchClinicalNotes(
        ClinicalNoteSearchRequest.builder()
            .patientPk(PATIENT_PK)
            .sortOrders(List.of(sort(ClinicalNoteSort.NOTE_DATE, ASC, NULLS_FIRST)))
            .build());

    query.assertSorters(sorters("noteDate", Sorters.sorter(true, true), "pk", Sorters.ascending()));
  }
}
