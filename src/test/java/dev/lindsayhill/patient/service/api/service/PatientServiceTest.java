package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.BlazeTestSupport.sort;
import static dev.lindsayhill.patient.service.api.BlazeTestSupport.sorters;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_ID;
import static dev.lindsayhill.patient.service.api.FhirTestData.PATIENT_PK;
import static dev.lindsayhill.patient.service.api.FhirTestData.utc;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_FIRST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_LAST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.ASC;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.DESC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.blazebit.persistence.CriteriaBuilderFactory;
import com.blazebit.persistence.PagedList;
import com.blazebit.persistence.view.EntityViewManager;
import com.blazebit.persistence.view.Sorters;
import dev.lindsayhill.patient.service.api.BlazeTestSupport;
import dev.lindsayhill.patient.service.api.BlazeTestSupport.FluentQuery;
import dev.lindsayhill.patient.service.api.BlazeTestSupport.TestPagedList;
import dev.lindsayhill.patient.service.api.controller.dto.PatientView;
import dev.lindsayhill.patient.service.api.controller.dto.request.PatientSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.PatientSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto.FhirPatientName;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.PatientName;
import dev.lindsayhill.patient.service.api.model.enums.Gender;
import dev.lindsayhill.patient.service.api.model.enums.PatientNameType;
import dev.lindsayhill.patient.service.api.repository.jpa.PatientRepository;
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
class PatientServiceTest {

  @Mock private PatientRepository patientRepository;

  @Mock private EntityManager entityManager;
  @Mock private EntityViewManager entityViewManager;
  @Mock private CriteriaBuilderFactory builderFactory;

  @InjectMocks private PatientService patientService;

  @Captor private ArgumentCaptor<Patient> patientCaptor;
  @Captor private ArgumentCaptor<String> patientIdCaptor;

  private static FhirPatientDto dto(FhirPatientName... names) {
    return FhirPatientDto.builder()
        .id(PATIENT_ID)
        .fhirPatientNames(List.of(names))
        .gender(Gender.FEMALE)
        .birthDate(utc(1985, 3, 12))
        .isActive(false)
        .build();
  }

  private static FhirPatientName fhirName(PatientNameType use, String family, String... given) {
    return FhirPatientName.builder()
        .nameType(use)
        .familyName(family)
        .givenNames(List.of(given))
        .build();
  }

  private static PatientName name(
      Patient patient, PatientNameType use, String family, String givenName, String firstName) {
    return PatientName.builder()
        .patient(patient)
        .nameType(use)
        .familyName(family)
        .givenName(givenName)
        .firstName(firstName)
        .build();
  }

  @Test
  void processPatient_new_savesPatientWithNonBlankNames() {
    FhirPatientName blankName = FhirPatientName.builder().build();

    patientService.processPatient(
        dto(fhirName(PatientNameType.OFFICIAL, "Smith", "Jane", "Ann"), blankName));

    Patient expected =
        Patient.builder()
            .patientId(PATIENT_ID)
            .gender(Gender.FEMALE)
            .birthDate(utc(1985, 3, 12))
            .isActive(false)
            .build();
    expected
        .getPatientNames()
        .add(name(expected, PatientNameType.OFFICIAL, "Smith", "Jane Ann", "Jane"));
    verify(patientRepository).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(patientRepository).save(patientCaptor.capture());
    assertThat(patientCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
  }

  @Test
  void processPatient_existing_mergesNewNamesAndUpdatesGenderAndActive() {
    Patient existing =
        Patient.builder()
            .pk(PATIENT_PK)
            .patientId(PATIENT_ID)
            .gender(Gender.UNKNOWN)
            .birthDate(utc(1985, 3, 12))
            .isActive(true)
            .build();
    existing
        .getPatientNames()
        .add(name(existing, PatientNameType.OFFICIAL, "SMITH", "JANE", "JANE"));
    when(patientRepository.findByPatientId(PATIENT_ID)).thenReturn(existing);

    // The official name matches the existing one ignoring case, so only the nickname is added
    patientService.processPatient(
        dto(
            fhirName(PatientNameType.OFFICIAL, "Smith", "Jane"),
            fhirName(PatientNameType.NICKNAME, null, "Janie")));

    Patient expected =
        Patient.builder()
            .pk(PATIENT_PK)
            .patientId(PATIENT_ID)
            .gender(Gender.FEMALE)
            .birthDate(utc(1985, 3, 12))
            .isActive(false)
            .build();
    expected
        .getPatientNames()
        .add(name(expected, PatientNameType.OFFICIAL, "SMITH", "JANE", "JANE"));
    expected
        .getPatientNames()
        .add(name(expected, PatientNameType.NICKNAME, null, "Janie", "Janie"));
    verify(patientRepository).findByPatientId(patientIdCaptor.capture());
    assertThat(patientIdCaptor.getValue()).isEqualTo(PATIENT_ID);
    verify(patientRepository).save(patientCaptor.capture());
    assertThat(patientCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
  }

  private FluentQuery stubSearch(PagedList<PatientView> results) {
    return BlazeTestSupport.stubSearch(
        builderFactory, entityManager, entityViewManager, Patient.class, "patient", results);
  }

  private FluentQuery stubSearch() {
    return stubSearch(new TestPagedList<>(List.of(), 1, 10, 0));
  }

  @Test
  void searchPatients_noFilters_searchesAllPatientsPagesAndSortsByDefault() {
    PatientView view = mock(PatientView.class);
    FluentQuery query = stubSearch(new TestPagedList<>(List.of(view), 3, 10, 21));

    PagedResponse<PatientView> result =
        patientService.searchPatients(
            PatientSearchRequest.builder().searchText("  ").genders(List.of()).page(3).build());

    assertThat(result)
        .usingRecursiveComparison()
        .isEqualTo(new PagedResponse<>(List.of(view), 3, 10, 1, 21L, 3));
    verify(query.viewQuery()).page(20, 10);
    verify(query.criteria(), never()).innerJoin(anyString(), anyString());
    verify(query.criteria(), never()).whereOr();
    query.assertSorters(
        sorters(
            "sortName",
            Sorters.ascending(true),
            "sortPatientId",
            Sorters.ascending(true),
            "pk",
            Sorters.ascending()));
  }

  @Test
  void searchPatients_searchText_matchesPatientIdOrAnyNameRow() {
    FluentQuery query = stubSearch();

    patientService.searchPatients(PatientSearchRequest.builder().searchText(" JANE ").build());

    verify(query.criteria(), times(2)).whereOr();
    verify(query.whereOr()).where("LOWER(patient.patientId)");
    verify(query.whereOr()).whereExists();
    verify(query.subqueryInitiator()).from(PatientName.class, "searchName");
    verify(query.subquery()).where("searchName.patient");
    verify(query.restriction()).eqExpression("patient");
    verify(query.whereOr()).where("LOWER(searchName.givenName)");
    verify(query.whereOr()).where("LOWER(searchName.familyName)");
    verify(query.whereOr())
        .where(
            "LOWER(CONCAT(COALESCE(searchName.givenName, ''), ' ', COALESCE(searchName.familyName, '')))");
    verify(query.restriction(), times(4)).like();
    verify(query.like(), times(4)).value("%jane%");
    verify(query.escape(), times(4)).escape(SearchUtils.LIKE_ESCAPE);
    verify(query.whereOr(), times(2)).endOr();
    verify(query.subquery()).end();
    verify(query.whereOr(), never()).where("patient.pk");
  }

  @Test
  void searchPatients_numericSearchText_alsoMatchesPkExactly() {
    FluentQuery query = stubSearch();

    patientService.searchPatients(PatientSearchRequest.builder().searchText("12").build());

    verify(query.whereOr()).where("patient.pk");
    verify(query.restriction()).eq(12L);
    verify(query.like(), times(4)).value("%12%");
  }

  @Test
  void searchPatients_filters_appliesGendersBirthDateRangeAndActive() {
    FluentQuery query = stubSearch();
    List<Gender> genders = List.of(Gender.FEMALE, Gender.OTHER);

    patientService.searchPatients(
        PatientSearchRequest.builder()
            .genders(genders)
            .dateOfBirthFrom(utc(1980, 1, 1))
            .dateOfBirthTo(utc(1990, 12, 31))
            .isActive(true)
            .build());

    verify(query.criteria()).where("patient.gender");
    verify(query.restriction()).in(genders);
    verify(query.criteria(), times(2)).where("patient.birthDate");
    verify(query.restriction()).ge(utc(1980, 1, 1));
    verify(query.restriction()).le(utc(1990, 12, 31));
    verify(query.criteria()).where("patient.isActive");
    verify(query.restriction()).eq(true);
  }

  @Test
  void searchPatients_sortOrders_sortsInRequestOrderWithPkLast() {
    FluentQuery query = stubSearch();

    patientService.searchPatients(
        PatientSearchRequest.builder()
            .sortOrders(
                List.of(
                    sort(PatientSort.BIRTH_DATE, DESC, NULLS_LAST),
                    sort(PatientSort.NAME, ASC, NULLS_FIRST),
                    sort(PatientSort.PATIENT_ID, DESC, NULLS_FIRST)))
            .build());

    query.assertSorters(
        sorters(
            "birthDate",
            Sorters.sorter(false, false),
            "sortName",
            Sorters.sorter(true, true),
            "sortPatientId",
            Sorters.sorter(false, true),
            "pk",
            Sorters.ascending()));
  }
}
