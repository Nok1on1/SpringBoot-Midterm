package org.example.midtermproject.dto.request;

import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.example.midtermproject.entity.Character;

public record SearchBookRequest(
    @Size(max = 255, message = "{validation.name.size}")
    String name,

    @PastOrPresent(message = "{validation.publishDate.pastOrPresent}")
    LocalDate publishedAfter,

    Set<Long> authorIds,

    List<Long> characterIds,

    List<Character.Role> characterRoles
) {

}
