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
import dev.lindsayhill.patient.service.api.controller.dto.ProcedureView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ProcedureSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.ProcedureSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirProcedureDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.Procedure;
import dev.lindsayhill.patient.service.api.model.entity.ProcedureCode;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.ProcedureMapper;
import dev.lindsayhill.patient.service.api.model.mapper.TerminologyCodeMapper;
import dev.lindsayhill.patient.service.api.repository.blaze.ProcedureViewRepository;
import dev.lindsayhill.patient.service.api.repository.jpa.ProcedureRepository;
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
public class ProcedureService {

  private final ProcedureRepository procedureRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;
  private final TerminologyCodeService terminologyCodeService;
  private final ProcedureViewRepository procedureViewRepository;
  private final EntityManager entityManager;
  private final EntityViewManager entityViewManager;
  private final CriteriaBuilderFactory builderFactory;

  public Procedure findByPatientPkAndProcedureId(Long patientPk, String procedureId) {
    return procedureRepository.findByPatientPkAndProcedureId(patientPk, procedureId);
  }

  /** Returns the procedure's view, or throws 404 if it doesn't exist. */
  public ProcedureView getProcedureViewByPk(Long procedurePk) {
    ProcedureView view = procedureViewRepository.findByPk(procedurePk);
    if (view == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Procedure not found");
    }
    return view;
  }

  public PagedResponse<ProcedureView> searchProcedures(ProcedureSearchRequest request) {
    CriteriaBuilder<Procedure> cb =
        builderFactory
            .create(entityManager, Procedure.class, "procedure")
            .innerJoin("procedure.patient", "patient")
            .where("patient.pk")
            .eq(request.getPatientPk());

    applyTextSearch(cb, request.getSearchText());
    applyPerformedDateTimeFilter(
        cb, request.getPerformedDateTimeFrom(), request.getPerformedDateTimeTo());

    EntityViewSetting<ProcedureView, CriteriaBuilder<ProcedureView>> setting =
        EntityViewSetting.create(ProcedureView.class);
    applySort(setting, request.getSortOrders());

    PagedList<ProcedureView> results =
        entityViewManager
            .applySetting(setting, cb)
            .page(
                SearchUtils.getFirstResult(request.getPage(), request.getPageSize()),
                request.getPageSize())
            .getResultList();
    return PagedResponse.from(results, request.getPageSize());
  }

  /** Matches the recorded text or the alphabetically-first code display, ignoring case. */
  private void applyTextSearch(CriteriaBuilder<Procedure> cb, String searchText) {
    if (StringUtils.isBlank(searchText)) {
      return;
    }
    String likePattern = SearchUtils.getLikePattern(searchText.trim().toLowerCase());

    WhereOrBuilder<CriteriaBuilder<Procedure>> or =
        cb.whereOr()
            .where("LOWER(procedure.recordedText)")
            .like()
            .value(likePattern)
            .escape(SearchUtils.LIKE_ESCAPE);

    // Same code as ProcedureView.codeDisplay
    or.whereSubquery()
        .from(ProcedureCode.class, "searchCode")
        .select("MIN(LOWER(searchCode.terminologyCode.display))")
        .where("searchCode.procedure")
        .eqExpression("procedure")
        .end()
        .like()
        .value(likePattern)
        .escape(SearchUtils.LIKE_ESCAPE);

    or.endOr();
  }

  private void applyPerformedDateTimeFilter(
      CriteriaBuilder<Procedure> cb,
      ZonedDateTime performedDateTimeFrom,
      ZonedDateTime performedDateTimeTo) {
    if (performedDateTimeFrom != null) {
      cb.where("procedure.performedDateTime").ge(performedDateTimeFrom);
    }
    if (performedDateTimeTo != null) {
      cb.where("procedure.performedDateTime").le(performedDateTimeTo);
    }
  }

  /**
   * Sorts on ProcedureView attributes, in request order, with pk last as the tie-breaker. With no
   * sort orders, the most recently performed procedures come first.
   */
  private void applySort(
      EntityViewSetting<ProcedureView, ?> setting, List<SortOrder<ProcedureSort>> sortOrders) {
    if (CollectionUtils.isEmpty(sortOrders)) {
      setting.addAttributeSorter("performedDateTime", Sorters.descending(false));
    } else {
      for (SortOrder<ProcedureSort> sortOrder : sortOrders) {
        String attribute =
            switch (sortOrder.getField()) {
              case PERFORMED_DATE_TIME -> "performedDateTime";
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
   * Resolves the subject patient, performer and codes of a validated FHIR Procedure, then saves it,
   * or if one with the same patient and procedureId already exists, updates it and syncs its codes,
   * all in one transaction. Returns {@code null} if the procedure is skipped.
   */
  @Transactional
  public Procedure processProcedure(FhirProcedureDto dto) {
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
    Procedure incoming = buildProcedure(dto, patient, performer);

    Procedure existing =
        findByPatientPkAndProcedureId(incoming.getPatient().getPk(), incoming.getProcedureId());

    if (existing == null) {
      return procedureRepository.save(incoming);
    }

    existing.setStatus(incoming.getStatus());
    existing.setRecordedText(incoming.getRecordedText());
    existing.setPerformedDateTime(incoming.getPerformedDateTime());
    existing.setPerformedPeriodStart(incoming.getPerformedPeriodStart());
    existing.setPerformedPeriodEnd(incoming.getPerformedPeriodEnd());
    existing.setPerformer(incoming.getPerformer());
    syncCodes(existing, incoming);

    return procedureRepository.save(existing);
  }

  /** Finds the patient referenced by the procedure's subject, or {@code null}. */
  private Patient resolvePatient(FhirProcedureDto dto) {
    CareParty subject;
    try {
      subject = CarePartyMapper.toCareParty(dto.getSubject());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map subject reference for procedureId={}. Skipping.", dto.getId(), ex);
      return null;
    }

    Patient patient = patientService.findByPatientId(subject.getCarePartyValue());
    if (patient == null) {
      log.warn(
          "Patient not found for procedure, patientId={}, procedureId={}. Skipping.",
          subject.getCarePartyValue(),
          dto.getId());
    }
    return patient;
  }

  /**
   * Maps the first performer's actor and finds or creates it, or {@code null} if it can't be
   * mapped. The table holds one care party, so any other performers are ignored.
   */
  private CareParty resolvePerformer(FhirProcedureDto dto) {
    if (dto.getPerformer().size() > 1) {
      log.info(
          "Procedure has {} performers, keeping the first, procedureId={}",
          dto.getPerformer().size(),
          dto.getId());
    }
    CareParty performer;
    try {
      performer = CarePartyMapper.toCareParty(dto.getPerformer().getFirst().getActor());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map performer reference for procedureId={}. Skipping.", dto.getId(), ex);
      return null;
    }
    // Outside the try: an exception through this transactional proxy marks the tx rollback-only
    return carePartyService.findOrCreate(performer);
  }

  /** Maps the procedure and attaches its codes. */
  private Procedure buildProcedure(FhirProcedureDto dto, Patient patient, CareParty performer) {
    Procedure procedure =
        ProcedureMapper.INSTANCE.toProcedure(dto, patient, recordedText(dto.getCode()), performer);

    resolveCodes(dto.getCode()).forEach(procedure::addCode);
    return procedure;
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
   * Updates the existing procedure's codes in place, matching by terminology code pk, so a code
   * that stays is never deleted and re-inserted.
   */
  private void syncCodes(Procedure existing, Procedure incoming) {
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
}
