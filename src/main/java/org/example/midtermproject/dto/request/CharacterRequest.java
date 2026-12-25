package org.example.midtermproject.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.example.midtermproject.entity.Character;

public record CharacterRequest(
    @NotBlank(message = "{validation.name.required}")
    @Size(max = 100, message = "{validation.name.size}")
    String name,

    @NotNull(message = "{validation.role.required}")
    Character.Role role
) {

}
