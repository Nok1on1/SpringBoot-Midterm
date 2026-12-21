package org.example.midtermproject.dto.request;

import jakarta.validation.constraints.NotNull;
import org.example.midtermproject.entity.AppUser;

public record ChangeRoleRequest(

    @NotNull(message = "Role is required")
    AppUser.Role role
) {

}
