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
import dev.lindsayhill.patient.service.api.controller.dto.MedicationRequestListView;
import dev.lindsayhill.patient.service.api.controller.dto.MedicationRequestView;
import dev.lindsayhill.patient.service.api.controller.dto.request.MedicationRequestSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.MedicationRequestUpdateRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.MedicationRequestSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirMedicationRequestDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.MedicationRequest;
import dev.lindsayhill.patient.service.api.model.entity.MedicationRequestCode;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.model.enums.MedicationRequestStatus;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.MedicationRequestMapper;
import dev.lindsayhill.patient.service.api.model.mapper.TerminologyCodeMapper;
import dev.lindsayhill.patient.service.api.repository.blaze.MedicationRequestViewRepository;
import dev.lindsayhill.patient.service.api.repository.jpa.MedicationRequestRepository;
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
public class MedicationRequestService {

  private final MedicationRequestRepository medicationRequestRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;
  private final TerminologyCodeService terminologyCodeService;
  private final MedicationRequestViewRepository medicationRequestViewRepository;
  private final EntityManager entityManager;
  private final EntityViewManager entityViewManager;
  private final CriteriaBuilderFactory builderFactory;

  public MedicationRequest findByPatientPkAndMedicationRequestId(
      Long patientPk, String medicationRequestId) {
    return medicationRequestRepository.findByPatientPkAndMedicationRequestId(
        patientPk, medicationRequestId);
  }

  /** Returns the medication request's view, or throws 404 if it doesn't exist. */
  public MedicationRequestView getMedicationRequestViewByPk(Long medicationRequestPk) {
    MedicationRequestView view = medicationRequestViewRepository.findByPk(medicationRequestPk);
    if (view == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Medication request not found");
    }
    return view;
  }

  /**
   * Sets the medication request's status, if it belongs to the given patient. A status that's
   * already the current one is left untouched, so its updated date isn't churned.
   */
  @Transactional
  public MedicationRequestView updateMedicationRequest(
      Long medicationRequestPk, MedicationRequestUpdateRequest request) {
    MedicationRequest medicationRequest =
        medicationRequestRepository.findById(medicationRequestPk).orElse(null);
    if (medicationRequest == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Medication request not found");
    }
    Patient patient = patientService.findByPk(request.getPatientPk());
    if (patient == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found");
    }
    if (!medicationRequest.getPatient().getPk().equals(patient.getPk())) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST, "Medication request does not belong to the specified patient");
    }

    if (medicationRequest.getStatus() != request.getStatus()) {
      medicationRequest.setStatus(request.getStatus());
      medicationRequestRepository.saveAndFlush(medicationRequest);
    }
    return getMedicationRequestViewByPk(medicationRequestPk);
  }

  public PagedResponse<MedicationRequestListView> searchMedicationRequests(
      MedicationRequestSearchRequest request) {
    CriteriaBuilder<MedicationRequest> cb =
        builderFactory
            .create(entityManager, MedicationRequest.class, "medicationRequest")
            .innerJoin("medicationRequest.patient", "patient")
            .where("patient.pk")
            .eq(request.getPatientPk());

    applyTextSearch(cb, request.getSearchText());
    applyStatusFilter(cb, request.getStatuses());
    applyAuthoredOnFilter(cb, request.getAuthoredOnFrom(), request.getAuthoredOnTo());

    EntityViewSetting<MedicationRequestListView, CriteriaBuilder<MedicationRequestListView>>
        setting = EntityViewSetting.create(MedicationRequestListView.class);
    applySort(setting, request.getSortOrders());

    PagedList<MedicationRequestListView> results =
        entityViewManager
            .applySetting(setting, cb)
            .page(
                SearchUtils.getFirstResult(request.getPage(), request.getPageSize()),
                request.getPageSize())
            .getResultList();
    return PagedResponse.from(results, request.getPageSize());
  }

  /** Matches the recorded text or the alphabetically-first medication display, ignoring case. */
  private void applyTextSearch(CriteriaBuilder<MedicationRequest> cb, String searchText) {
    if (StringUtils.isBlank(searchText)) {
      return;
    }
    String likePattern = SearchUtils.getLikePattern(searchText.trim().toLowerCase());

    WhereOrBuilder<CriteriaBuilder<MedicationRequest>> or =
        cb.whereOr()
            .where("LOWER(medicationRequest.recordedText)")
            .like()
            .value(likePattern)
            .escape(SearchUtils.LIKE_ESCAPE);

    // Same value as MedicationRequestListView.sortMedicationDisplay
    or.whereSubquery()
        .from(MedicationRequestCode.class, "searchCode")
        .select("MIN(LOWER(searchCode.terminologyCode.display))")
        .where("searchCode.medicationRequest")
        .eqExpression("medicationRequest")
        .end()
        .like()
        .value(likePattern)
        .escape(SearchUtils.LIKE_ESCAPE);

    or.endOr();
  }

  private void applyStatusFilter(
      CriteriaBuilder<MedicationRequest> cb, List<MedicationRequestStatus> statuses) {
    if (CollectionUtils.isEmpty(statuses)) {
      return;
    }
    cb.where("medicationRequest.status").in(statuses);
  }

  private void applyAuthoredOnFilter(
      CriteriaBuilder<MedicationRequest> cb,
      ZonedDateTime authoredOnFrom,
      ZonedDateTime authoredOnTo) {
    if (authoredOnFrom != null) {
      cb.where("medicationRequest.authoredOn").ge(authoredOnFrom);
    }
    if (authoredOnTo != null) {
      cb.where("medicationRequest.authoredOn").le(authoredOnTo);
    }
  }

  /**
   * Sorts on MedicationRequestListView attributes, in request order, with pk last as the
   * tie-breaker. Done on the view setting because the medication display is a subquery.
   */
  private void applySort(
      EntityViewSetting<MedicationRequestListView, ?> setting,
      List<SortOrder<MedicationRequestSort>> sortOrders) {
    if (CollectionUtils.isEmpty(sortOrders)) {
      setting.addAttributeSorter("sortMedicationDisplay", Sorters.ascending(false));
    } else {
      for (SortOrder<MedicationRequestSort> sortOrder : sortOrders) {
        String attribute =
            switch (sortOrder.getField()) {
              case MEDICATION_DISPLAY -> "sortMedicationDisplay";
              case AUTHORED_ON -> "authoredOn";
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
   * Resolves the subject patient, requester and medication codes of a validated FHIR
   * MedicationRequest, then saves it, or if one with the same patient and medicationRequestId
   * already exists, updates it and syncs its codes, all in one transaction. Returns {@code null} if
   * the medication request is skipped.
   */
  @Transactional
  public MedicationRequest processMedicationRequest(FhirMedicationRequestDto dto) {
    Patient patient = resolvePatient(dto);
    if (patient == null) {
      return null;
    }
    CareParty requester = null;
    if (dto.getRequester() != null) {
      requester = resolveRequester(dto);
      if (requester == null) {
        return null;
      }
    }
    MedicationRequest incoming = buildMedicationRequest(dto, patient, requester);

    MedicationRequest existing =
        findByPatientPkAndMedicationRequestId(
            incoming.getPatient().getPk(), incoming.getMedicationRequestId());

    if (existing == null) {
      return medicationRequestRepository.save(incoming);
    }

    existing.setStatus(incoming.getStatus());
    existing.setIntent(incoming.getIntent());
    existing.setRecordedText(incoming.getRecordedText());
    existing.setAuthoredOn(incoming.getAuthoredOn());
    existing.setRequester(incoming.getRequester());
    existing.setDosageInstructions(incoming.getDosageInstructions());
    syncCodes(existing, incoming);

    return medicationRequestRepository.save(existing);
  }

  /** Finds the patient referenced by the medication request's subject, or {@code null}. */
  private Patient resolvePatient(FhirMedicationRequestDto dto) {
    CareParty subject;
    try {
      subject = CarePartyMapper.toCareParty(dto.getSubject());
    } catch (IllegalArgumentException ex) {
      log.warn(
          "Failed to map subject reference for medicationRequestId={}. Skipping.", dto.getId(), ex);
      return null;
    }

    Patient patient = patientService.findByPatientId(subject.getCarePartyValue());
    if (patient == null) {
      log.warn(
          "Patient not found for medication request, patientId={}, medicationRequestId={}."
              + " Skipping.",
          subject.getCarePartyValue(),
          dto.getId());
    }
    return patient;
  }

  /** Maps the requester and finds or creates it, or {@code null} if it can't be mapped. */
  private CareParty resolveRequester(FhirMedicationRequestDto dto) {
    CareParty requester;
    try {
      requester = CarePartyMapper.toCareParty(dto.getRequester());
    } catch (IllegalArgumentException ex) {
      log.warn(
          "Failed to map requester reference for medicationRequestId={}. Skipping.",
          dto.getId(),
          ex);
      return null;
    }
    // Outside the try: an exception through this transactional proxy marks the tx rollback-only
    return carePartyService.findOrCreate(requester);
  }

  /** Maps the medication request and attaches its medication codes. */
  private MedicationRequest buildMedicationRequest(
      FhirMedicationRequestDto dto, Patient patient, CareParty requester) {
    MedicationRequest medicationRequest =
        MedicationRequestMapper.INSTANCE.toMedicationRequest(
            dto, patient, recordedText(dto), requester);

    resolveCodes(
            TerminologyCodeMapper.INSTANCE.fromDisplayCodings(
                dto.getMedicationCodeableConcept().getCoding()))
        .forEach(medicationRequest::addCode);
    return medicationRequest;
  }

  /** The medication's {@code text}, or the first coding display if the text is blank. */
  private static String recordedText(FhirMedicationRequestDto dto) {
    FhirCodingExtendedOptionalTextDto medication = dto.getMedicationCodeableConcept();
    if (StringUtils.isNotBlank(medication.getText())) {
      return medication.getText();
    }
    return medication.getCoding().stream()
        .map(FhirCodingExtendedDto.FhirCodingDisplayDto::getDisplay)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  private Set<TerminologyCode> resolveCodes(Set<TerminologyCode> codes) {
    return codes.stream().map(terminologyCodeService::findOrCreate).collect(Collectors.toSet());
  }

  /**
   * Updates the existing medication request's codes in place, matching rows by terminology code pk,
   * so a code that stays is never deleted and re-inserted.
   */
  private void syncCodes(MedicationRequest existing, MedicationRequest incoming) {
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
