package dev.lindsayhill.patient.service.api.model.enums;

/**
 * Role a {@code TerminologyCode} plays on a {@code Condition}, stored in {@code
 * condition_code.condition_code_type}.
 */
public enum ConditionCodeType {
  CONDITION_CODE,
  CLINICAL_STATUS,
  VERIFICATION_STATUS
}
