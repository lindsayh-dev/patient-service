package dev.lindsayhill.patient.service.api.util;

import lombok.experimental.UtilityClass;

@UtilityClass
public class SearchUtils {

  /** Escape character for {@link #getLikePattern}; pass it to Blaze's {@code .escape(...)}. */
  public static final char LIKE_ESCAPE = '\\';

  public static int getFirstResult(int pageNumber, int pageSize) {
    return (pageNumber - 1) * pageSize;
  }

  /**
   * Wraps the text in {@code %} for a contains match. Any {@code %}, {@code _} or {@code \} in the
   * text are escaped with {@link #LIKE_ESCAPE}, so they match literally.
   */
  public static String getLikePattern(String searchText) {
    if (searchText == null) {
      return null;
    }
    String escaped = searchText.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    return "%" + escaped + "%";
  }
}
