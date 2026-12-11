package dev.lindsayhill.patient.service.api.controller.dto.response;

import com.blazebit.persistence.PagedList;
import java.util.List;

public record PagedResponse<T>(
    List<T> content, int page, int pageSize, int currentPageSize, long totalSize, int totalPages) {

  public static <T> PagedResponse<T> from(PagedList<T> pagedList, int pageSize) {
    return new PagedResponse<>(
        List.copyOf(pagedList),
        pagedList.getPage(),
        pageSize,
        pagedList.size(),
        pagedList.getTotalSize(),
        pagedList.getTotalPages());
  }
}
