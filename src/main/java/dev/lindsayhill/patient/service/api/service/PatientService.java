package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_FIRST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.ASC;

import com.blazebit.persistence.CriteriaBuilder;
import com.blazebit.persistence.CriteriaBuilderFactory;
import com.blazebit.persistence.PagedList;
import com.blazebit.persistence.WhereOrBuilder;
import com.blazebit.persistence.view.EntityViewManager;
import com.blazebit.persistence.view.EntityViewSetting;
import com.blazebit.persistence.view.Sorters;
import dev.lindsayhill.patient.service.api.controller.dto.PatientView;
import dev.lindsayhill.patient.service.api.controller.dto.request.PatientSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.PatientSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirPatientDto;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.PatientName;
import dev.lindsayhill.patient.service.api.model.enums.Gender;
import dev.lindsayhill.patient.service.api.model.mapper.PatientMapper;
import dev.lindsayhill.patient.service.api.repository.blaze.PatientViewRepository;
import dev.lindsayhill.patient.service.api.repository.jpa.PatientRepository;
import dev.lindsayhill.patient.service.api.util.SearchUtils;
import io.micrometer.common.util.StringUtils;
import jakarta.persistence.EntityManager;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.Strings;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class PatientService {

  private final PatientRepository patientRepository;
  private final PatientViewRepository patientViewRepository;
  private final EntityManager entityManager;
  private final EntityViewManager entityViewManager;
  private final CriteriaBuilderFactory builderFactory;

  public Patient findByPk(Long pk) {
    return patientRepository.findById(pk).orElse(null);
  }

  public Patient findByPatientId(String patientId) {
    return patientRepository.findByPatientId(patientId);
  }

  /** Returns the patient's view, or throws 404 if it doesn't exist. */
  public PatientView getPatientViewByPatientPk(Long pk) {
    PatientView view = patientViewRepository.findByPk(pk);
    if (view == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found");
    }
    return view;
  }

  /**
   * Maps a validated FHIR Patient DTO to a {@link Patient} and saves it, or if one with the same
   * patientId already exists, merges its names (skipping duplicates by nameType, givenName and
   * familyName) and updates gender and isActive. Runs in a transaction so the existing patient's
   * lazy names can be loaded.
   */
  @Transactional
  public Patient processPatient(FhirPatientDto fhirPatientDto) {
    Patient incoming = PatientMapper.INSTANCE.toPatient(fhirPatientDto);
    Patient existing = findByPatientId(incoming.getPatientId());
    if (!CollectionUtils.isEmpty(incoming.getPatientNames())) {
      incoming.setPatientNames(
          incoming.getPatientNames().stream()
              .filter(name ->
                  name.getNameType() != null
                      || StringUtils.isNotBlank(name.getGivenName())
                      || StringUtils.isNotBlank(name.getFamilyName()))
              .toList());
    }

    if (existing == null) {
      if (incoming.getPatientNames() != null) {
        incoming.getPatientNames().forEach(name -> name.setPatient(incoming));
      }
      return patientRepository.save(incoming);
    }

    mergePatientNames(existing, incoming.getPatientNames());
    existing.setGender(incoming.getGender());
    existing.setIsActive(incoming.getIsActive());
    return patientRepository.save(existing);
  }

  public PagedResponse<PatientView> searchPatients(PatientSearchRequest request) {
    // No join on patientNames: name search uses EXISTS and name sort uses a view subquery, so a
    // patient with several names stays one row
    CriteriaBuilder<Patient> cb = builderFactory.create(entityManager, Patient.class, "patient");
    applyTextSearch(cb, request.getSearchText());
    applyGenderFilter(cb, request.getGenders());
    applyDateOfBirthFilter(cb, request.getDateOfBirthFrom(), request.getDateOfBirthTo());
    applyIsActiveFilter(cb, request.getIsActive());

    EntityViewSetting<PatientView, CriteriaBuilder<PatientView>> setting =
        EntityViewSetting.create(PatientView.class);
    applySort(setting, request.getSortOrders());

    PagedList<PatientView> results =
        entityViewManager
            .applySetting(setting, cb)
            .page(
                SearchUtils.getFirstResult(request.getPage(), request.getPageSize()),
                request.getPageSize())
            .getResultList();
    return PagedResponse.from(results, request.getPageSize());
  }

  private static void mergePatientNames(Patient existing, List<PatientName> incomingNames) {
    if (CollectionUtils.isEmpty(incomingNames)) {
      return;
    }

    for (PatientName name : incomingNames) {
      boolean duplicate =
          existing.getPatientNames().stream()
              .anyMatch(existingName ->
                  Objects.equals(existingName.getNameType(), name.getNameType())
                      && Strings.CI.equals(existingName.getGivenName(), name.getGivenName())
                      && Strings.CI.equals(existingName.getFamilyName(), name.getFamilyName()));
      if (!duplicate) {
        name.setPatient(existing);
        existing.getPatientNames().add(name);
      }
    }
  }

  private void applyTextSearch(CriteriaBuilder<Patient> cb, String searchText) {
    if (StringUtils.isBlank(searchText)) {
      return;
    }

    String trimmed = searchText.trim();
    String likePattern = SearchUtils.getLikePattern(trimmed.toLowerCase());

    WhereOrBuilder<CriteriaBuilder<Patient>> or =
        cb.whereOr()
            .where("LOWER(patient.patientId)")
            .like()
            .value(likePattern)
            .escape(SearchUtils.LIKE_ESCAPE);

    // Numeric text also matches the pk exactly, not as a substring (so "1" doesn't match pk 10,
    // 21...)
    Long pk = parsePk(trimmed);
    if (pk != null) {
      or.where("patient.pk").eq(pk);
    }

    // EXISTS per name, so given and family name are matched on the same name row
    or.whereExists()
        .from(PatientName.class, "searchName")
        .where("searchName.patient")
        .eqExpression("patient")
        .whereOr()
        .where("LOWER(searchName.givenName)")
        .like()
        .value(likePattern)
        .escape(SearchUtils.LIKE_ESCAPE)
        .where("LOWER(searchName.familyName)")
        .like()
        .value(likePattern)
        .escape(SearchUtils.LIKE_ESCAPE)
        .where(
            "LOWER(CONCAT(COALESCE(searchName.givenName, ''), ' ', COALESCE(searchName.familyName, '')))")
        .like()
        .value(likePattern)
        .escape(SearchUtils.LIKE_ESCAPE)
        .endOr()
        .end();

    or.endOr();
  }

  private static Long parsePk(String text) {
    if (!text.chars().allMatch(Character::isDigit)) {
      return null;
    }
    try {
      return Long.valueOf(text);
    } catch (NumberFormatException ex) {
      return null; // too long for a Long
    }
  }

  private void applyGenderFilter(CriteriaBuilder<Patient> cb, List<Gender> genders) {
    if (CollectionUtils.isEmpty(genders)) {
      return;
    }
    cb.where("patient.gender").in(genders);
  }

  private void applyDateOfBirthFilter(
      CriteriaBuilder<Patient> cb, ZonedDateTime dateOfBirthFrom, ZonedDateTime dateOfBirthTo) {
    if (dateOfBirthFrom != null) {
      cb.where("patient.birthDate").ge(dateOfBirthFrom);
    }
    if (dateOfBirthTo != null) {
      cb.where("patient.birthDate").le(dateOfBirthTo);
    }
  }

  private void applyIsActiveFilter(CriteriaBuilder<Patient> cb, Boolean isActive) {
    if (isActive != null) {
      cb.where("patient.isActive").eq(isActive);
    }
  }

  /**
   * Sorts on PatientView attributes, in request order, with pk last as the only tie-breaker so
   * later sort fields still apply. Done on the view setting because the name sort is a subquery.
   */
  private void applySort(
      EntityViewSetting<PatientView, ?> setting, List<SortOrder<PatientSort>> sortOrders) {
    if (CollectionUtils.isEmpty(sortOrders)) {
      setting.addAttributeSorter("sortName", Sorters.ascending(true));
      setting.addAttributeSorter("sortPatientId", Sorters.ascending(true));
    } else {
      for (SortOrder<PatientSort> sortOrder : sortOrders) {
        String attribute =
            switch (sortOrder.getField()) {
              case PATIENT_ID -> "sortPatientId";
              case NAME -> "sortName";
              case BIRTH_DATE -> "birthDate";
            };
        setting.addAttributeSorter(
            attribute,
            Sorters.sorter(
                ASC.equals(sortOrder.getDirection()),
                NULLS_FIRST.equals(sortOrder.getNullHandling())));
      }
    }
    setting.addAttributeSorter("pk", Sorters.ascending());
  }
}
