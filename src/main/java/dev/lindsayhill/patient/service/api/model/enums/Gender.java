package dev.lindsayhill.patient.service.api.model.enums;

import com.fasterxml.jackson.annotation.JsonAlias;

public enum Gender {
  @JsonAlias("female")
  FEMALE,

  @JsonAlias("male")
  MALE,

  @JsonAlias("other")
  OTHER,

  @JsonAlias("unknown")
  UNKNOWN
}
