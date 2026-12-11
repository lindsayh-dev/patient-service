package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonAlias;

public enum Gender {
  @JsonAlias({"female", "f", "FEMALE"})
  FEMALE,

  @JsonAlias({"male", "m", "MALE"})
  MALE,

  @JsonAlias({"other", "o", "OTHER"})
  OTHER,

  @JsonAlias({"unknown", "u", "UNKNOWN"})
  UNKNOWN
}
