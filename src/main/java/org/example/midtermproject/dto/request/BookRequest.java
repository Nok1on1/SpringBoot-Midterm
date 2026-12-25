package org.example.midtermproject.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.Set;

public record BookRequest(
    @NotBlank(message = "{validation.name.required}")
    @Size(max = 255, message = "{validation.name.size}")
    String name,

    @Size(max = 2500, message = "{validation.description.size}")
    String description,

    @PastOrPresent(message = "{validation.publishDate.pastOrPresent}")
    LocalDate publishDate,

    @NotEmpty(message = "{validation.authors.required}")
    Set<@Positive(message = "{validation.authorId.positive}") Long> authorIds
) {

}
