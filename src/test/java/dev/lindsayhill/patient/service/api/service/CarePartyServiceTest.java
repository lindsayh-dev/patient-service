package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.FhirTestData.careParty;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.repository.jpa.CarePartyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CarePartyServiceTest {

  @Mock private CarePartyRepository carePartyRepository;

  @InjectMocks private CarePartyService carePartyService;

  @Captor private ArgumentCaptor<CareParty> carePartyCaptor;
  @Captor private ArgumentCaptor<String> typeCaptor;
  @Captor private ArgumentCaptor<String> valueCaptor;

  private void verifyLookup() {
    verify(carePartyRepository)
        .findByCarePartyTypeAndCarePartyValue(typeCaptor.capture(), valueCaptor.capture());
    assertThat(typeCaptor.getValue()).isEqualTo("Practitioner");
    assertThat(valueCaptor.getValue()).isEqualTo("dr-1");
  }

  @Test
  void findOrCreate_notFound_savesIncoming() {
    carePartyService.findOrCreate(careParty("Practitioner", "dr-1", "Dr One"));
    verifyLookup();
    verify(carePartyRepository).save(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(careParty("Practitioner", "dr-1", "Dr One"));
  }

  @Test
  void findOrCreate_foundWithSameDisplay_returnsExistingWithoutSaving() {
    CareParty existing = careParty("Practitioner", "dr-1", "Dr One");
    existing.setPk(3L);
    when(carePartyRepository.findByCarePartyTypeAndCarePartyValue("Practitioner", "dr-1"))
        .thenReturn(existing);

    CareParty result = carePartyService.findOrCreate(careParty("Practitioner", "dr-1", "Dr One"));

    assertThat(result).isSameAs(existing);
    verifyLookup();
    verify(carePartyRepository, never()).save(any());
  }

  @Test
  void findOrCreate_foundWithNewDisplay_updatesDisplay() {
    CareParty existing = careParty("Practitioner", "dr-1", "Dr Old");
    existing.setPk(3L);
    when(carePartyRepository.findByCarePartyTypeAndCarePartyValue("Practitioner", "dr-1"))
        .thenReturn(existing);

    carePartyService.findOrCreate(careParty("Practitioner", "dr-1", "Dr New"));

    CareParty expected = careParty("Practitioner", "dr-1", "Dr New");
    expected.setPk(3L);
    verifyLookup();
    verify(carePartyRepository).save(carePartyCaptor.capture());
    assertThat(carePartyCaptor.getValue()).usingRecursiveComparison().isEqualTo(expected);
  }
}
