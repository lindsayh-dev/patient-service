package dev.lindsayhill.patient.service.api.service;

import static dev.lindsayhill.patient.service.api.FhirTestData.SNOMED;
import static dev.lindsayhill.patient.service.api.FhirTestData.code;
import static dev.lindsayhill.patient.service.api.FhirTestData.savedCode;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import dev.lindsayhill.patient.service.api.repository.jpa.TerminologyCodeRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TerminologyCodeServiceTest {

  @Mock private TerminologyCodeRepository terminologyCodeRepository;

  @InjectMocks private TerminologyCodeService terminologyCodeService;

  @Captor private ArgumentCaptor<TerminologyCode> codeCaptor;
  @Captor private ArgumentCaptor<String> systemCaptor;
  @Captor private ArgumentCaptor<String> codeValueCaptor;

  private void verifyLookup() {
    verify(terminologyCodeRepository)
        .findByCodeSystemAndCode(systemCaptor.capture(), codeValueCaptor.capture());
    assertThat(systemCaptor.getValue()).isEqualTo(SNOMED);
    assertThat(codeValueCaptor.getValue()).isEqualTo("44054006");
  }

  @Test
  void findOrCreate_notFound_savesIncoming() {
    terminologyCodeService.findOrCreate(code(SNOMED, "44054006", "Diabetes"));

    verifyLookup();
    verify(terminologyCodeRepository).save(codeCaptor.capture());
    assertThat(codeCaptor.getValue())
        .usingRecursiveComparison()
        .isEqualTo(code(SNOMED, "44054006", "Diabetes"));
  }

  @Test
  void findOrCreate_found_returnsExistingWithoutSaving() {
    TerminologyCode existing = savedCode(7L, SNOMED, "44054006", "Diabetes");
    when(terminologyCodeRepository.findByCodeSystemAndCode(SNOMED, "44054006"))
        .thenReturn(existing);

    TerminologyCode result =
        terminologyCodeService.findOrCreate(code(SNOMED, "44054006", "Diabetes"));

    assertThat(result).isSameAs(existing);
    verifyLookup();
    verify(terminologyCodeRepository, never()).save(any());
  }
}
