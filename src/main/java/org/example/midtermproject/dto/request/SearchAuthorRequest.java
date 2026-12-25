package org.example.midtermproject.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record SearchAuthorRequest(
    @Size(max = 100, message = "{validation.firstName.size}")
    String firstName,

    @Size(max = 100, message = "{validation.lastName.size}")
    String lastName,

    @Email(message = "{validation.email.invalid}")
    @Size(max = 255, message = "{validation.email.size}")
    String email,

    @Past(message = "{validation.birthDate.past}")
    LocalDate birthDate
) {

}
