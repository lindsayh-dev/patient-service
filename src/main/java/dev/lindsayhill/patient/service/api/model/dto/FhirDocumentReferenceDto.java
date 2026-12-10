package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import dev.lindsayhill.patient.service.api.model.enums.DocumentReferenceStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.ZonedDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.apache.commons.lang3.StringUtils;

@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@Data
public class FhirDocumentReferenceDto {

  @NotBlank(message = "document reference id cannot be blank") private String id;

  @NotNull(message = "status cannot be null") private DocumentReferenceStatus status;

  private @Valid FhirCodingExtendedOptionalTextDto type;

  @NotNull(message = "subject cannot be null") private @Valid FhirReferenceDto subject;

  @NotNull(message = "date cannot be null") private ZonedDateTime date;

  private List<@Valid FhirReferenceDto> author;

  @NotEmpty(message = "content cannot be empty") private List<@Valid FhirDocumentContentDto> content;

  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  @Data
  public static class FhirDocumentContentDto {

    @NotNull(message = "attachment cannot be null") private @Valid FhirAttachmentDto attachment;
  }

  /**
   * A FHIR Attachment, with either a {@code url} (e.g. {@code Binary/binary-001}) or inline base64
   * {@code data}.
   */
  @Builder
  @AllArgsConstructor
  @NoArgsConstructor
  @JsonIgnoreProperties(ignoreUnknown = true)
  @Data
  @ToString(exclude = "data")
  public static class FhirAttachmentDto {

    private String contentType;

    private String url;

    private String data;

    @JsonIgnore
    @AssertTrue(message = "attachment url or data is required") public boolean isUrlOrData() {
      return StringUtils.isNotBlank(url) || StringUtils.isNotBlank(data);
    }

    @JsonIgnore
    @AssertTrue(message = "attachment data must be base64") public boolean isDataBase64() {
      return FhirBinaryDto.isBase64OrBlank(data);
    }
  }
}
