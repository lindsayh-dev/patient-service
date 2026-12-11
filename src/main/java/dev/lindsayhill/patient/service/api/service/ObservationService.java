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
import dev.lindsayhill.patient.service.api.controller.dto.ObservationView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ObservationSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.ObservationSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirObservationDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirObservationDto.FhirObservationComponentDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Observation;
import dev.lindsayhill.patient.service.api.model.entity.ObservationCode;
import dev.lindsayhill.patient.service.api.model.entity.ObservationValue;
import dev.lindsayhill.patient.service.api.model.entity.ObservationValueCode;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.ObservationStatus;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.ObservationMapper;
import dev.lindsayhill.patient.service.api.model.mapper.ObservationValueMapper;
import dev.lindsayhill.patient.service.api.model.mapper.TerminologyCodeMapper;
import dev.lindsayhill.patient.service.api.repository.blaze.ObservationViewRepository;
import dev.lindsayhill.patient.service.api.repository.jpa.ObservationRepository;
import dev.lindsayhill.patient.service.api.util.SearchUtils;
import jakarta.persistence.EntityManager;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Slf4j
public class ObservationService {

  private final ObservationRepository observationRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;
  private final TerminologyCodeService terminologyCodeService;
  private final ObservationViewRepository observationViewRepository;
  private final EntityManager entityManager;
  private final EntityViewManager entityViewManager;
  private final CriteriaBuilderFactory builderFactory;

  public Observation findByPatientPkAndObservationId(Long patientPk, String observationId) {
    return observationRepository.findByPatientPkAndObservationId(patientPk, observationId);
  }

  /** Returns the observation's view, or throws 404 if it doesn't exist. */
  public ObservationView getObservationViewByPk(Long observationPk) {
    ObservationView view = observationViewRepository.findByPk(observationPk);
    if (view == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Observation not found");
    }
    return view;
  }

  public PagedResponse<ObservationView> searchObservations(ObservationSearchRequest request) {
    CriteriaBuilder<Observation> cb =
        builderFactory
            .create(entityManager, Observation.class, "observation")
            .innerJoin("observation.patient", "patient")
            .where("patient.pk")
            .eq(request.getPatientPk());

    applyTextSearch(cb, request.getSearchText());
    applyStatusFilter(cb, request.getStatuses());
    applyEffectiveDateTimeFilter(
        cb, request.getEffectiveDateTimeFrom(), request.getEffectiveDateTimeTo());

    EntityViewSetting<ObservationView, CriteriaBuilder<ObservationView>> setting =
        EntityViewSetting.create(ObservationView.class);
    applySort(setting, request.getSortOrders());

    PagedList<ObservationView> results =
        entityViewManager
            .applySetting(setting, cb)
            .page(
                SearchUtils.getFirstResult(request.getPage(), request.getPageSize()),
                request.getPageSize())
            .getResultList();
    return PagedResponse.from(results, request.getPageSize());
  }

  /**
   * Matches the recorded text, the alphabetically-first code display, or any value's component
   * name, ignoring case.
   */
  private void applyTextSearch(CriteriaBuilder<Observation> cb, String searchText) {
    if (StringUtils.isBlank(searchText)) {
      return;
    }
    String likePattern = SearchUtils.getLikePattern(searchText.trim().toLowerCase());

    WhereOrBuilder<CriteriaBuilder<Observation>> or =
        cb.whereOr()
            .where("LOWER(observation.recordedText)")
            .like()
            .value(likePattern)
            .escape(SearchUtils.LIKE_ESCAPE);

    // Same value as ObservationView.sortCodeDisplay
    or.whereSubquery()
        .from(ObservationCode.class, "searchCode")
        .select("MIN(LOWER(searchCode.terminologyCode.display))")
        .where("searchCode.observation")
        .eqExpression("observation")
        .end()
        .like()
        .value(likePattern)
        .escape(SearchUtils.LIKE_ESCAPE);

    // A value whose component name (ObservationValueView.componentName) matches
    or.whereExists()
        .from(ObservationValue.class, "searchValue")
        .select("1")
        .where("searchValue.observation")
        .eqExpression("observation")
        .whereSubquery()
        .from(ObservationValueCode.class, "searchValueCode")
        .select("MIN(LOWER(searchValueCode.terminologyCode.display))")
        .where("searchValueCode.observationValue")
        .eqExpression("searchValue")
        .end()
        .like()
        .value(likePattern)
        .escape(SearchUtils.LIKE_ESCAPE)
        .end();

    or.endOr();
  }

  private void applyStatusFilter(
      CriteriaBuilder<Observation> cb, List<ObservationStatus> statuses) {
    if (CollectionUtils.isEmpty(statuses)) {
      return;
    }
    cb.where("observation.status").in(statuses);
  }

  private void applyEffectiveDateTimeFilter(
      CriteriaBuilder<Observation> cb,
      ZonedDateTime effectiveDateTimeFrom,
      ZonedDateTime effectiveDateTimeTo) {
    if (effectiveDateTimeFrom != null) {
      cb.where("observation.effectiveDateTime").ge(effectiveDateTimeFrom);
    }
    if (effectiveDateTimeTo != null) {
      cb.where("observation.effectiveDateTime").le(effectiveDateTimeTo);
    }
  }

  /**
   * Sorts on ObservationView attributes, in request order, with pk last as the tie-breaker. Done on
   * the view setting because the code display is a subquery.
   */
  private void applySort(
      EntityViewSetting<ObservationView, ?> setting, List<SortOrder<ObservationSort>> sortOrders) {
    if (CollectionUtils.isEmpty(sortOrders)) {
      setting.addAttributeSorter("sortCodeDisplay", Sorters.ascending(false));
    } else {
      for (SortOrder<ObservationSort> sortOrder : sortOrders) {
        String attribute =
            switch (sortOrder.getField()) {
              case CODE_DISPLAY -> "sortCodeDisplay";
              case EFFECTIVE_DATE_TIME -> "effectiveDateTime";
            };
        setting.addAttributeSorter(
            attribute,
            Sorters.sorter(
                sortOrder.getDirection() == ASC, sortOrder.getNullHandling() == NULLS_FIRST));
      }
    }
    setting.addAttributeSorter("pk", Sorters.ascending());
  }

  /**
   * Resolves the subject patient, performer, codes and values of a validated FHIR Observation, then
   * saves it, or if one with the same patient and observationId already exists, updates it and
   * syncs its codes and values, all in one transaction. Returns {@code null} if the observation is
   * skipped.
   */
  @Transactional
  public Observation processObservation(FhirObservationDto dto) {
    Patient patient = resolvePatient(dto);
    if (patient == null) {
      return null;
    }
    CareParty performer = null;
    if (!CollectionUtils.isEmpty(dto.getPerformer())) {
      performer = resolvePerformer(dto);
      if (performer == null) {
        return null;
      }
    }
    Observation incoming = buildObservation(dto, patient, performer);

    Observation existing =
        findByPatientPkAndObservationId(incoming.getPatient().getPk(), incoming.getObservationId());

    if (existing == null) {
      return observationRepository.save(incoming);
    }

    existing.setStatus(incoming.getStatus());
    existing.setRecordedText(incoming.getRecordedText());
    existing.setEffectiveDateTime(incoming.getEffectiveDateTime());
    existing.setPerformer(incoming.getPerformer());
    syncCodes(existing, incoming);
    syncValues(existing, incoming);

    return observationRepository.save(existing);
  }

  /** Finds the patient referenced by the observation's subject, or {@code null}. */
  private Patient resolvePatient(FhirObservationDto dto) {
    CareParty subject;
    try {
      subject = CarePartyMapper.toCareParty(dto.getSubject());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map subject reference for observationId={}. Skipping.", dto.getId(), ex);
      return null;
    }

    Patient patient = patientService.findByPatientId(subject.getCarePartyValue());
    if (patient == null) {
      log.warn(
          "Patient not found for observation, patientId={}, observationId={}. Skipping.",
          subject.getCarePartyValue(),
          dto.getId());
    }
    return patient;
  }

  /**
   * Maps the first performer and finds or creates it, or {@code null} if it can't be mapped. The
   * table holds one care party, so any other performers are ignored.
   */
  private CareParty resolvePerformer(FhirObservationDto dto) {
    if (dto.getPerformer().size() > 1) {
      log.info(
          "Observation has {} performers, keeping the first, observationId={}",
          dto.getPerformer().size(),
          dto.getId());
    }
    CareParty performer;
    try {
      performer = CarePartyMapper.toCareParty(dto.getPerformer().getFirst());
    } catch (IllegalArgumentException ex) {
      log.warn(
          "Failed to map performer reference for observationId={}. Skipping.", dto.getId(), ex);
      return null;
    }
    // Outside the try: an exception through this transactional proxy marks the tx rollback-only
    return carePartyService.findOrCreate(performer);
  }

  /** Maps the observation and attaches its codes, its own value, and its component values. */
  private Observation buildObservation(
      FhirObservationDto dto, Patient patient, CareParty performer) {
    Observation observation =
        ObservationMapper.INSTANCE.toObservation(
            dto, patient, recordedText(dto.getCode()), performer);

    resolveCodes(dto.getCode()).forEach(observation::addCode);

    ObservationValue value = ObservationValueMapper.toObservationValue(dto);
    if (value != null) {
      observation.addValue(value);
    }

    if (dto.getComponent() != null) {
      for (FhirObservationComponentDto component : dto.getComponent()) {
        ObservationValue componentValue = ObservationValueMapper.toObservationValue(component);
        resolveCodes(component.getCode()).forEach(componentValue::addCode);
        observation.addValue(componentValue);
      }
    }
    return observation;
  }

  /** The code's {@code text}, or the first coding display if the text is blank. */
  private static String recordedText(FhirCodingExtendedOptionalTextDto code) {
    if (StringUtils.isNotBlank(code.getText())) {
      return code.getText();
    }
    return code.getCoding().stream()
        .map(FhirCodingExtendedDto.FhirCodingDisplayDto::getDisplay)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  private Set<TerminologyCode> resolveCodes(FhirCodingExtendedOptionalTextDto code) {
    return TerminologyCodeMapper.INSTANCE.fromDisplayCodings(code.getCoding()).stream()
        .map(terminologyCodeService::findOrCreate)
        .collect(Collectors.toSet());
  }

  /**
   * Updates the existing observation's codes in place, matching by terminology code pk, so a code
   * that stays is never deleted and re-inserted.
   */
  private void syncCodes(Observation existing, Observation incoming) {
    Map<Long, TerminologyCode> incomingByPk =
        incoming.getTerminologyCodes().stream()
            .collect(Collectors.toMap(TerminologyCode::getPk, Function.identity(), (a, b) -> a));

    existing
        .getCodes()
        .removeIf(code -> !incomingByPk.containsKey(code.getTerminologyCode().getPk()));

    Set<Long> existingPks =
        existing.getTerminologyCodes().stream()
            .map(TerminologyCode::getPk)
            .collect(Collectors.toSet());

    incomingByPk.forEach((pk, code) -> {
      if (!existingPks.contains(pk)) {
        existing.addCode(code);
      }
    });
  }

  /**
   * Updates the existing observation's values in place. A value is matched by its set of code pks:
   * the observation's own value has none, and each component value has its component's codes. A
   * matched value is updated, unmatched incoming values are added, and existing values no longer
   * present are removed.
   */
  private void syncValues(Observation existing, Observation incoming) {
    Map<Set<Long>, ObservationValue> incomingByKey =
        incoming.getValues().stream()
            .collect(
                Collectors.toMap(ObservationService::valueKey, Function.identity(), (a, b) -> a));

    existing.getValues().removeIf(value -> !incomingByKey.containsKey(valueKey(value)));

    Map<Set<Long>, ObservationValue> existingByKey =
        existing.getValues().stream()
            .collect(
                Collectors.toMap(ObservationService::valueKey, Function.identity(), (a, b) -> a));

    incomingByKey.forEach((key, incomingValue) -> {
      ObservationValue existingValue = existingByKey.get(key);
      if (existingValue == null) {
        existing.addValue(incomingValue);
      } else {
        existingValue.copyValueFrom(incomingValue);
      }
    });
  }

  private static Set<Long> valueKey(ObservationValue value) {
    return value.getTerminologyCodes().stream()
        .map(TerminologyCode::getPk)
        .collect(Collectors.toSet());
  }
}
