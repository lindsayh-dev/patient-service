package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.NullHandling.NULLS_FIRST;
import static dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder.SortOrderDirection.ASC;

import com.blazebit.persistence.CriteriaBuilder;
import com.blazebit.persistence.CriteriaBuilderFactory;
import com.blazebit.persistence.PagedList;
import com.blazebit.persistence.view.EntityViewManager;
import com.blazebit.persistence.view.EntityViewSetting;
import com.blazebit.persistence.view.Sorters;
import dev.lindsayhill.patient.service.api.controller.dto.ClinicalNoteListView;
import dev.lindsayhill.patient.service.api.controller.dto.ClinicalNoteView;
import dev.lindsayhill.patient.service.api.controller.dto.request.ClinicalNoteSearchRequest;
import dev.lindsayhill.patient.service.api.controller.dto.request.SortOrder;
import dev.lindsayhill.patient.service.api.controller.dto.response.PagedResponse;
import dev.lindsayhill.patient.service.api.controller.enums.ClinicalNoteSort;
import dev.lindsayhill.patient.service.api.model.dto.FhirClinicalNoteDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.ClinicalNote;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.enums.ClinicalNoteStatus;
import dev.lindsayhill.patient.service.api.model.mapper.CarePartyMapper;
import dev.lindsayhill.patient.service.api.model.mapper.ClinicalNoteMapper;
import dev.lindsayhill.patient.service.api.repository.blaze.ClinicalNoteViewRepository;
import dev.lindsayhill.patient.service.api.repository.jpa.ClinicalNoteRepository;
import dev.lindsayhill.patient.service.api.util.SearchUtils;
import jakarta.persistence.EntityManager;
import java.time.ZonedDateTime;
import java.util.List;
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
public class ClinicalNoteService {

  private final ClinicalNoteRepository clinicalNoteRepository;
  private final PatientService patientService;
  private final CarePartyService carePartyService;
  private final ClinicalNoteViewRepository clinicalNoteViewRepository;
  private final EntityManager entityManager;
  private final EntityViewManager entityViewManager;
  private final CriteriaBuilderFactory builderFactory;

  public ClinicalNote findByPatientPkAndClinicalNoteId(Long patientPk, String clinicalNoteId) {
    return clinicalNoteRepository.findByPatientPkAndClinicalNoteId(patientPk, clinicalNoteId);
  }

  /** Returns the clinical note's view, or throws 404 if it doesn't exist. */
  public ClinicalNoteView getClinicalNoteViewByPk(Long clinicalNotePk) {
    ClinicalNoteView view = clinicalNoteViewRepository.findByPk(clinicalNotePk);
    if (view == null) {
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Clinical note not found");
    }
    return view;
  }

  public PagedResponse<ClinicalNoteListView> searchClinicalNotes(
      ClinicalNoteSearchRequest request) {
    CriteriaBuilder<ClinicalNote> cb =
        builderFactory
            .create(entityManager, ClinicalNote.class, "clinicalNote")
            .innerJoin("clinicalNote.patient", "patient")
            .where("patient.pk")
            .eq(request.getPatientPk());

    applyTextSearch(cb, request.getSearchText());
    applyStatusFilter(cb, request.getStatuses());
    applyNoteDateFilter(cb, request.getNoteDateFrom(), request.getNoteDateTo());

    EntityViewSetting<ClinicalNoteListView, CriteriaBuilder<ClinicalNoteListView>> setting =
        EntityViewSetting.create(ClinicalNoteListView.class);
    applySort(setting, request.getSortOrders());

    PagedList<ClinicalNoteListView> results =
        entityViewManager
            .applySetting(setting, cb)
            .page(
                SearchUtils.getFirstResult(request.getPage(), request.getPageSize()),
                request.getPageSize())
            .getResultList();
    return PagedResponse.from(results, request.getPageSize());
  }

  /** Matches the note content, ignoring case. */
  private void applyTextSearch(CriteriaBuilder<ClinicalNote> cb, String searchText) {
    if (StringUtils.isBlank(searchText)) {
      return;
    }
    cb.where("LOWER(clinicalNote.content)")
        .like()
        .value(SearchUtils.getLikePattern(searchText.trim().toLowerCase()))
        .escape(SearchUtils.LIKE_ESCAPE);
  }

  private void applyStatusFilter(
      CriteriaBuilder<ClinicalNote> cb, List<ClinicalNoteStatus> statuses) {
    if (CollectionUtils.isEmpty(statuses)) {
      return;
    }
    cb.where("clinicalNote.status").in(statuses);
  }

  private void applyNoteDateFilter(
      CriteriaBuilder<ClinicalNote> cb, ZonedDateTime noteDateFrom, ZonedDateTime noteDateTo) {
    if (noteDateFrom != null) {
      cb.where("clinicalNote.noteDate").ge(noteDateFrom);
    }
    if (noteDateTo != null) {
      cb.where("clinicalNote.noteDate").le(noteDateTo);
    }
  }

  /**
   * Sorts on ClinicalNoteListView attributes, in request order, with pk last as the tie-breaker.
   * Defaults to the most recent note first.
   */
  private void applySort(
      EntityViewSetting<ClinicalNoteListView, ?> setting,
      List<SortOrder<ClinicalNoteSort>> sortOrders) {
    if (CollectionUtils.isEmpty(sortOrders)) {
      setting.addAttributeSorter("noteDate", Sorters.descending(false));
    } else {
      for (SortOrder<ClinicalNoteSort> sortOrder : sortOrders) {
        String attribute =
            switch (sortOrder.getField()) {
              case NOTE_DATE -> "noteDate";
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
   * Resolves the subject patient and author of a validated ClinicalNote, then saves it, or if one
   * with the same patient and clinicalNoteId already exists, updates it, all in one transaction.
   * Returns {@code null} if the clinical note is skipped.
   */
  @Transactional
  public ClinicalNote processClinicalNote(FhirClinicalNoteDto dto) {
    Patient patient = resolvePatient(dto);
    if (patient == null) {
      return null;
    }
    CareParty author = null;
    if (dto.getAuthor() != null) {
      author = resolveAuthor(dto);
      if (author == null) {
        return null;
      }
    }
    ClinicalNote incoming = ClinicalNoteMapper.INSTANCE.toClinicalNote(dto, patient, author);

    ClinicalNote existing =
        findByPatientPkAndClinicalNoteId(
            incoming.getPatient().getPk(), incoming.getClinicalNoteId());

    if (existing == null) {
      return clinicalNoteRepository.save(incoming);
    }

    existing.setStatus(incoming.getStatus());
    existing.setNoteDate(incoming.getNoteDate());
    existing.setContent(incoming.getContent());
    existing.setAuthor(incoming.getAuthor());

    return clinicalNoteRepository.save(existing);
  }

  /** Finds the patient referenced by the clinical note's subject, or {@code null}. */
  private Patient resolvePatient(FhirClinicalNoteDto dto) {
    CareParty subject;
    try {
      subject = CarePartyMapper.toCareParty(dto.getSubject());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map subject reference for clinicalNoteId={}. Skipping.", dto.getId(), ex);
      return null;
    }

    Patient patient = patientService.findByPatientId(subject.getCarePartyValue());
    if (patient == null) {
      log.warn(
          "Patient not found for clinical note, patientId={}, clinicalNoteId={}. Skipping.",
          subject.getCarePartyValue(),
          dto.getId());
    }
    return patient;
  }

  /** Maps the author and finds or creates it, or {@code null} if it can't be mapped. */
  private CareParty resolveAuthor(FhirClinicalNoteDto dto) {
    CareParty author;
    try {
      author = CarePartyMapper.toCareParty(dto.getAuthor());
    } catch (IllegalArgumentException ex) {
      log.warn("Failed to map author reference for clinicalNoteId={}. Skipping.", dto.getId(), ex);
      return null;
    }
    // Outside the try: an exception through this transactional proxy marks the tx rollback-only
    return carePartyService.findOrCreate(author);
  }
}
