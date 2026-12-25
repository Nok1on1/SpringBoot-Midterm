package org.example.midtermproject.util;

import java.lang.reflect.Field;
import org.example.midtermproject.annotations.SortableFieldCache;
import org.example.midtermproject.dto.request.PaginationRequest;
import org.example.midtermproject.exception.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public final class PageableUtils {

  private final Class<?> entityClass;

  public PageableUtils(Class<?> entityClass) {
    this.entityClass = entityClass;
  }

  public Pageable of(PaginationRequest pagination) {
    return of(pagination.getPage(), pagination.getSize(), pagination.getSortBy(),
        pagination.getSortDir());
  }

  public Pageable of(int page, int size, String sortBy, String direction) {
    Field sortField = SortableFieldCache.getSortableField(entityClass, sortBy);

    if (sortField == null) {
      throw new BadRequestException("error.sort.invalid.property", sortBy,
          SortableFieldCache.getSortableFieldsString(entityClass));
    }

    Sort.Direction sortDirection = Sort.Direction.fromOptionalString(direction)
        .orElseThrow(() -> new BadRequestException("error.sort.invalid.direction", direction));

    return PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
  }
}
