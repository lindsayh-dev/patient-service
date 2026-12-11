package dev.lindsayhill.patient.service.api.util;

import dev.lindsayhill.patient.service.api.model.entity.PatientName;
import java.util.Comparator;
import java.util.List;
import lombok.experimental.UtilityClass;
import org.springframework.util.CollectionUtils;

@UtilityClass
public class PatientNameUtil {

  public static PatientName getHighestPriorityName(List<PatientName> names) {
    if (CollectionUtils.isEmpty(names)) {
      return null;
    }
    return names.stream()
        .max(
            Comparator.comparingInt(
                n -> n.getNameType() != null ? n.getNameType().getPriority() : 0))
        .orElse(null);
  }
}
