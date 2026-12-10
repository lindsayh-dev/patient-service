package dev.lindsayhill.patient.service.api.model.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import java.util.Base64;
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
@ToString(exclude = "data")
public class FhirBinaryDto {

  @NotBlank(message = "binary id cannot be blank") private String id;

  @NotBlank(message = "content type cannot be blank") private String contentType;

  /** Base64-encoded content. */
  @NotBlank(message = "data cannot be blank") private String data;

  @JsonIgnore
  @AssertTrue(message = "data must be base64") public boolean isDataBase64() {
    return isBase64OrBlank(data);
  }

  /** {@code true} if the value is blank or valid base64. */
  public static boolean isBase64OrBlank(String value) {
    if (StringUtils.isBlank(value)) {
      return true;
    }
    try {
      Base64.getDecoder().decode(value);
      return true;
    } catch (IllegalArgumentException ex) {
      return false;
    }
  }
}
