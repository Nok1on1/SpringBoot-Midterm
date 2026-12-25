package org.example.midtermproject.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaginationRequest {

  @Min(value = 0, message = "{validation.page.min}")
  private int page = 0;

  @Min(value = 1, message = "{validation.page.size.min}")
  @Max(value = 200, message = "{validation.page.size.max}")
  private int size = 10;

  private String sortBy = "id";
  private String sortDir = "asc";
}
