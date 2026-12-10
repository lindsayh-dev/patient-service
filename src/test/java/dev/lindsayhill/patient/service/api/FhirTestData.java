package dev.lindsayhill.patient.service.api;

import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedDto.FhirCodingDisplayDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirCodingExtendedOptionalTextDto;
import dev.lindsayhill.patient.service.api.model.dto.FhirReferenceDto;
import dev.lindsayhill.patient.service.api.model.entity.CareParty;
import dev.lindsayhill.patient.service.api.model.entity.Patient;
import dev.lindsayhill.patient.service.api.model.entity.TerminologyCode;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;
import java.util.Set;
import org.mockito.stubbing.Answer;

/** Small builders shared by the unit tests, to keep test data short. */
public final class FhirTestData {

  public static final String SNOMED = "http://snomed.info/sct";
  public static final String PATIENT_ID = "p1";
  public static final Long PATIENT_PK = 1L;

  private FhirTestData() {}

  public static ZonedDateTime utc(int year, int month, int day) {
    return ZonedDateTime.of(year, month, day, 0, 0, 0, 0, ZoneOffset.UTC);
  }

  public static FhirReferenceDto reference(String reference, String display) {
    return FhirReferenceDto.builder().reference(reference).display(display).build();
  }

  public static FhirReferenceDto subject() {
    return reference("Patient/" + PATIENT_ID, null);
  }

  public static FhirCodingDisplayDto coding(String code, String display) {
    return FhirCodingDisplayDto.builder().system(SNOMED).code(code).display(display).build();
  }

  public static FhirCodingExtendedOptionalTextDto concept(
      String text, FhirCodingDisplayDto... codings) {
    return FhirCodingExtendedOptionalTextDto.builder().text(text).coding(Set.of(codings)).build();
  }

  public static Patient patient() {
    return Patient.builder().pk(PATIENT_PK).patientId(PATIENT_ID).build();
  }

  /** A care party as mapped from a FHIR reference, before it is saved. */
  public static CareParty careParty(String type, String value, String display) {
    return CareParty.builder().carePartyType(type).carePartyValue(value).display(display).build();
  }

  /** A terminology code as mapped from a FHIR coding, before it is saved. */
  public static TerminologyCode code(String system, String code, String display) {
    return TerminologyCode.builder().codeSystem(system).code(code).display(display).build();
  }

  /** A terminology code as returned by {@code TerminologyCodeService.findOrCreate}. */
  public static TerminologyCode savedCode(Long pk, String system, String code, String display) {
    return TerminologyCode.builder().pk(pk).codeSystem(system).code(code).display(display).build();
  }

  /** Answers {@code findOrCreate} with the saved code that has the same system and code. */
  public static Answer<TerminologyCode> findOrCreateFrom(TerminologyCode... savedCodes) {
    return invocation -> {
      TerminologyCode incoming = invocation.getArgument(0);
      return Arrays.stream(savedCodes)
          .filter(saved -> saved.getCodeSystem().equals(incoming.getCodeSystem()))
          .filter(saved -> saved.getCode().equals(incoming.getCode()))
          .findFirst()
          .orElseThrow();
    };
  }
}
