package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_FIRST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.ASC;

import com.blazebit.persistence.CriteriaBuilder;
import com.blazebit.persistence.CriteriaBuilderFactory;
import com.blazebit.persistence.PagedList;
import com.blazebit.persistence.SubqueryBuilder;
import com.blazebit.persistence.SubqueryInitiator;
import com.blazebit.persistence.WhereOrBuilder;
import com.blazebit.persistence.view.EntityViewManager;
import com.blazebit.persistence.view.EntityViewSetting;
import com.blazebit.persistence.view.Sorters;
import dev.lindsayhill.patient.service.api.controller.dto.ConditionView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ConditionSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.ConditionUpdateRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.ConditionSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirConditionDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Condition;
import dev.lindsayhill.patient.service.api.model.entity.ConditionCode;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalStatus;
import dev.lindsayhill.patient.service.api.model.enums.ConditionCodeType;
import dev.lindsayhill.patient.service.api.model.enums.VerificationStatus;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.ConditionMapper;
import dev.lindsayhill.patient.service.api.model.mapper.TerminologyCodeMapper;
import dev.lindsayhill.patient.service.api.repository.blaze.ConditionViewRepository;
import dev.lindsayhill.patient.service.api.repository.jpa.ConditionRepository;
import dev.lindsayhill.patient.service.api.util.SearchUtils;
import io.micrometer.common.util.StringUtils;
import jakarta.persistence.EntityManager;
import java.time.ZonedDateTime;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConditionService {

  /** Code types replaced as a whole on update, instead of merged code by code. */
  private static final Set<ConditionCodeType> REPLACED_CODE_TYPES =
      EnumSet.of(ConditionCodeType.CLINICAL_STATUS, ConditionCodeType.VERIFICATION_STATUS);

  private final ConditionRepository conditionRepository;
  private final ConditionViewRepository conditionViewRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;
  private final TerminologyCodeService terminologyCodeService;
  private final EntityManager entityManager;
  private final EntityViewManager entityViewManager;
  private final CriteriaBuilderFactory builderFactory;

  public Condition findByPatientPkAndConditionId(Long patientPk, String conditionId) {
    return conditionRepository.findByPatientPkAndConditionId(patientPk, conditionId);
  }

  /** Returns the condition's view, or throws 404 if it doesn't exist. */
  public ConditionView getConditionViewByConditionPk(Long conditionPk) {
    ConditionView view = conditionViewRepository.findByPk(conditionPk);
    if (view == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Condition not found");
    }
    return view;
  }

  /**
   * Replaces the condition's clinical and/or verification status. A status that's null in the
   * request, or already the condition's current status, is left untouched, so its code row and
   * history aren't churned. Uses the same code systems as ingested FHIR data so terminology codes
   * are shared, and ingestion doesn't see a changed status and revert it.
   */
  @Transactional
  public ConditionView updateCondition(Long conditionPk, ConditionUpdateRequest request) {
    Condition condition = conditionRepository.findById(conditionPk).orElse(null);
    if (condition == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Condition not found");
    }
    Patient patient = patientService.findByPk(request.getPatientPk());
    if (patient == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found");
    }

    if (!condition.getPatient().getPk().equals(patient.getPk())) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Condition does not belong to the specified patient");
    }

    Map<ConditionCodeType, TerminologyCode> changed = new EnumMap<>(ConditionCodeType.class);
    ClinicalStatus clinicalStatus = request.getClinicalStatus();
    if (clinicalStatus != null
        && !hasOnlyStatus(
            condition,
            ConditionCodeType.CLINICAL_STATUS,
            ClinicalStatus.CODE_SYSTEM,
            clinicalStatus.getValue())) {
      changed.put(
          ConditionCodeType.CLINICAL_STATUS,
          statusCode(
              ClinicalStatus.CODE_SYSTEM, clinicalStatus.getValue(), clinicalStatus.getDisplay()));
    }
    VerificationStatus verificationStatus = request.getVerificationStatus();
    if (verificationStatus != null
        && !hasOnlyStatus(
            condition,
            ConditionCodeType.VERIFICATION_STATUS,
            VerificationStatus.CODE_SYSTEM,
            verificationStatus.getValue())) {
      changed.put(
          ConditionCodeType.VERIFICATION_STATUS,
          statusCode(
              VerificationStatus.CODE_SYSTEM,
              verificationStatus.getValue(),
              verificationStatus.getDisplay()));
    }

    if (changed.isEmpty()) {
      return getConditionViewByConditionPk(condition.getPk());
    }

    boolean removed =
        condition.getCodes().removeIf(code -> changed.containsKey(code.getConditionCodeType()));
    if (removed) {
      // Hibernate runs inserts before deletes; flush the soft-delete first so a re-added code
      // doesn't hit uq_condition_code while its old row is still live
      conditionRepository.flush();
    }
    changed.forEach((type, code) -> condition.addCode(code, type));
    conditionRepository.saveAndFlush(condition);
    return getConditionViewByConditionPk(condition.getPk());
  }

  /** Whether the condition's only live code of this type is already the given status code. */
  private static boolean hasOnlyStatus(
      Condition condition, ConditionCodeType type, String codeSystem, String code) {
    Set<TerminologyCode> current = condition.getTerminologyCodes(type);
    return current.size() == 1
        && current.stream()
            .allMatch(tc -> codeSystem.equals(tc.getCodeSystem()) && code.equals(tc.getCode()));
  }

  private TerminologyCode statusCode(String codeSystem, String code, String display) {
    return terminologyCodeService.findOrCreate(
        TerminologyCode.builder().codeSystem(codeSystem).code(code).display(display).build());
  }

  public PagedResponse<ConditionView> searchConditions(ConditionSearchRequest request) {
    CriteriaBuilder<Condition> cb =
        builderFactory
            .create(entityManager, Condition.class, "condition")
            .innerJoin("condition.patient", "patient")
            .leftJoin("condition.recorder", "recorder")
            .where("patient.pk")
            .eq(request.getPatientPk());
    // Only conditions with at least one displayable condition code
    conditionCodesOfType(cb.whereExists(), "conditionCode", ConditionCodeType.CONDITION_CODE)
        .whereExpression("TRIM(conditionCode.terminologyCode.display) <> ''")
        .end();

    applyTextSearch(cb, request.getSearchText());
    applyClinicalStatusFilter(cb, request.getClinicalStatuses());
    applyVerificationStatusFilter(cb, request.getVerificationStatuses());
    applyOnsetDateFilter(cb, request.getOnsetDateTimeFrom(), request.getOnsetDateTimeTo());
    applyAbatementDateFilter(
        cb, request.getAbatementDateTimeFrom(), request.getAbatementDateTimeTo());
    EntityViewSetting<ConditionView, CriteriaBuilder<ConditionView>> setting =
        EntityViewSetting.create(ConditionView.class);
    applySort(setting, request.getSortOrders());

    PagedList<ConditionView> results =
        entityViewManager
            .applySetting(setting, cb)
            .page(
                SearchUtils.getFirstResult(request.getPage(), request.getPageSize()),
                request.getPageSize())
            .getResultList();
    return PagedResponse.from(results, request.getPageSize());
  }

  /**
   * Resolves the subject patient, recorder and terminology codes of a validated FHIR Condition,
   * then saves it, or if one with the same patient and conditionId already exists, updates its
   * abatement date, replaces its status codes if they changed and merges its condition codes, all
   * in one transaction. Returns {@code null} if the condition is skipped.
   */
  @Transactional
  public Condition processCondition(FhirConditionDto dto) {
    Patient patient = resolvePatient(dto);
    if (patient == null) {
      return null;
    }
    CareParty recorder = resolveRecorder(dto);
    if (recorder == null) {
      return null;
    }
    Condition incoming = buildCondition(dto, patient, recorder);

    Condition existing =
        findByPatientPkAndConditionId(incoming.getPatient().getPk(), incoming.getConditionId());

    if (existing == null) {
      return conditionRepository.save(incoming);
    }

    existing.setAbatementDateTime(incoming.getAbatementDateTime());
    syncCodes(existing, incoming);

    return conditionRepository.save(existing);
  }

  private void applyTextSearch(CriteriaBuilder<Condition> cb, String searchText) {
    if (StringUtils.isBlank(searchText)) {
      return;
    }

    String likePattern = SearchUtils.getLikePattern(searchText.toLowerCase());
    WhereOrBuilder<CriteriaBuilder<Condition>> or =
        cb.whereOr()
            .where("LOWER(recorder.display)")
            .like()
            .value(likePattern)
            .escape(SearchUtils.LIKE_ESCAPE)
            .where("LOWER(condition.recordedText)")
            .like()
            .value(likePattern)
            .escape(SearchUtils.LIKE_ESCAPE);

    // EXISTS rather than a join on codes, so one condition stays one row
    conditionCodesOfType(or.whereExists(), "searchCode", ConditionCodeType.CONDITION_CODE)
        .where("LOWER(searchCode.terminologyCode.display)")
        .like()
        .value(likePattern)
        .escape(SearchUtils.LIKE_ESCAPE)
        .end();

    or.endOr();
  }

  /**
   * Starts an EXISTS subquery over this condition's codes of the given type. Filters on codes use
   * EXISTS rather than a join so each filter checks its own code row, and a condition stays one
   * row.
   */
  private static <T> SubqueryBuilder<T> conditionCodesOfType(
      SubqueryInitiator<T> exists, String alias, ConditionCodeType type) {
    return exists
        .from(ConditionCode.class, alias)
        .where(alias + ".condition")
        .eqExpression("condition")
        .where(alias + ".conditionCodeType")
        .eq(type);
  }

  private void applyClinicalStatusFilter(
      CriteriaBuilder<Condition> cb, List<ClinicalStatus> clinicalStatuses) {
    if (CollectionUtils.isEmpty(clinicalStatuses)) {
      return;
    }
    Set<String> codes =
        clinicalStatuses.stream().map(ClinicalStatus::getValue).collect(Collectors.toSet());

    conditionCodesOfType(cb.whereExists(), "clinicalStatusCode", ConditionCodeType.CLINICAL_STATUS)
        .where("clinicalStatusCode.terminologyCode.code")
        .in(codes)
        .end();
  }

  private void applyVerificationStatusFilter(
      CriteriaBuilder<Condition> cb, List<VerificationStatus> verificationStatuses) {
    if (CollectionUtils.isEmpty(verificationStatuses)) {
      return;
    }
    Set<String> codes =
        verificationStatuses.stream().map(VerificationStatus::getValue).collect(Collectors.toSet());

    conditionCodesOfType(
            cb.whereExists(), "verificationStatusCode", ConditionCodeType.VERIFICATION_STATUS)
        .where("verificationStatusCode.terminologyCode.code")
        .in(codes)
        .end();
  }

  private void applyOnsetDateFilter(
      CriteriaBuilder<Condition> cb, ZonedDateTime onsetDateFrom, ZonedDateTime onsetDateTo) {
    if (onsetDateFrom != null) {
      cb.where("condition.onsetDateTime").ge(onsetDateFrom);
    }
    if (onsetDateTo != null) {
      cb.where("condition.onsetDateTime").le(onsetDateTo);
    }
  }

  private void applyAbatementDateFilter(
      CriteriaBuilder<Condition> cb,
      ZonedDateTime abatementDateFrom,
      ZonedDateTime abatementDateTo) {
    if (abatementDateFrom != null) {
      cb.where("condition.abatementDateTime").ge(abatementDateFrom);
    }
    if (abatementDateTo != null) {
      cb.where("condition.abatementDateTime").le(abatementDateTo);
    }
  }

  /**
   * Sorts on ConditionView attributes, in request order, with pk last as the tie-breaker. Done on
   * the view setting because conditionName is a subquery, which cb.orderBy can't take.
   */
  private void applySort(
      EntityViewSetting<ConditionView, ?> setting, List<SortOrder<ConditionSort>> sortOrders) {
    if (CollectionUtils.isEmpty(sortOrders)) {
      setting.addAttributeSorter("conditionName", Sorters.ascending(false));
    } else {
      for (SortOrder<ConditionSort> sortOrder : sortOrders) {
        String attribute =
            switch (sortOrder.getField()) {
              case ONSET_DATE -> "onsetDateTime";
              case ABATEMENT_DATE -> "abatementDateTime";
              case CONDITION_NAME -> "conditionName";
            };
        setting.addAttributeSorter(
            attribute,
            Sorters.sorter(
                sortOrder.getDirection() == ASC, sortOrder.getNullHandling() == NULLS_FIRST));
      }
    }
    setting.addAttributeSorter("pk", Sorters.ascending());
  }

  /** Finds the patient referenced by the condition's subject, or {@code null} if not found. */
  private Patient resolvePatient(FhirConditionDto dto) {
    CareParty subject;
    try {
      subject = CarePartyMapper.toCareParty(dto.getSubject());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map subject reference for conditionId={}. Skipping.", dto.getId(), ex);
      return null;
    }

    Patient patient = patientService.findByPatientId(subject.getCarePartyValue());
    if (patient == null) {
      log.warn(
          "Patient not found for condition, patientId={}, conditionId={}. Skipping.",
          subject.getCarePartyValue(),
          dto.getId());
    }
    return patient;
  }

  /**
   * Maps the condition's recorder and finds or creates it, or {@code null} if it can't be mapped.
   */
  private CareParty resolveRecorder(FhirConditionDto dto) {
    CareParty recorder;
    try {
      recorder = CarePartyMapper.toCareParty(dto.getRecorder());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map recorder reference for conditionId={}. Skipping.", dto.getId(), ex);
      return null;
    }
    // Outside the try: an exception through this transactional proxy marks the tx rollback-only
    return carePartyService.findOrCreate(recorder);
  }

  /** Maps the condition and attaches its condition, clinical status and verification codes. */
  private Condition buildCondition(FhirConditionDto dto, Patient patient, CareParty recorder) {
    Condition condition =
        ConditionMapper.INSTANCE.toCondition(dto, patient, dto.getCode().getText(), recorder);

    addCodes(
        condition,
        TerminologyCodeMapper.INSTANCE.fromExtendedCode(dto.getCode()),
        ConditionCodeType.CONDITION_CODE);
    addCodes(
        condition,
        TerminologyCodeMapper.INSTANCE.fromClinicalStatusCodings(
            dto.getClinicalStatus().getCoding()),
        ConditionCodeType.CLINICAL_STATUS);
    addCodes(
        condition,
        TerminologyCodeMapper.INSTANCE.fromVerificationStatusCodings(
            dto.getVerificationStatus().getCoding()),
        ConditionCodeType.VERIFICATION_STATUS);
    return condition;
  }

  /** Finds or creates each code and adds it to the condition with the given type. */
  private void addCodes(Condition condition, Set<TerminologyCode> codes, ConditionCodeType type) {
    resolveCodes(codes).forEach(code -> condition.addCode(code, type));
  }

  private Set<TerminologyCode> resolveCodes(Set<TerminologyCode> codes) {
    return codes.stream().map(terminologyCodeService::findOrCreate).collect(Collectors.toSet());
  }

  /**
   * Updates the existing condition's codes to match the incoming ones. Status codes are replaced as
   * a whole: if a status type's codes changed, every existing code of that type is soft-deleted and
   * the incoming ones are added, keeping the old statuses as history. Condition codes are merged,
   * so a code that stays keeps its row. Removals are flushed before adding, because Hibernate runs
   * inserts before deletes and a re-added code would otherwise hit the unique index while its old
   * row is still live.
   */
  private void syncCodes(Condition existing, Condition incoming) {
    Map<ConditionCodeType, Set<Long>> incomingPks = terminologyPksByType(incoming);
    Map<ConditionCodeType, Set<Long>> existingPks = terminologyPksByType(existing);

    Set<ConditionCodeType> replacedTypes =
        REPLACED_CODE_TYPES.stream()
            .filter(type ->
                !existingPks
                    .getOrDefault(type, Set.of())
                    .equals(incomingPks.getOrDefault(type, Set.of())))
            .collect(Collectors.toCollection(() -> EnumSet.noneOf(ConditionCodeType.class)));

    boolean removed =
        existing
            .getCodes()
            .removeIf(code ->
                replacedTypes.contains(code.getConditionCodeType())
                    || !incomingPks
                        .getOrDefault(code.getConditionCodeType(), Set.of())
                        .contains(code.getTerminologyCode().getPk()));
    if (removed) {
      conditionRepository.flush();
    }

    Map<ConditionCodeType, Set<Long>> keptPks = terminologyPksByType(existing);
    incoming
        .getCodes()
        .forEach(code -> {
          boolean added =
              keptPks
                  .computeIfAbsent(code.getConditionCodeType(), type -> new HashSet<>())
                  .add(code.getTerminologyCode().getPk());
          if (added) {
            existing.addCode(code.getTerminologyCode(), code.getConditionCodeType());
          }
        });
  }

  private static Map<ConditionCodeType, Set<Long>> terminologyPksByType(Condition condition) {
    return condition.getCodes().stream()
        .collect(
            Collectors.groupingBy(
                ConditionCode::getConditionCodeType,
                () -> new EnumMap<>(ConditionCodeType.class),
                Collectors.mapping(
                    code -> code.getTerminologyCode().getPk(),
                    Collectors.toCollection(HashSet::new))));
  }
}
