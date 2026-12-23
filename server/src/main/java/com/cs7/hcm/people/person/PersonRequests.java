package com.cs7.hcm.people.person;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/** JSON bodies accepted by the people API. */
final class PersonRequests {

    private static final String SURNAME_SIZE = "Прізвище має містити від 1 до 255 символів";
    private static final String NAME_SIZE = "Ім'я має містити від 1 до 255 символів";
    private static final String PATRONYMIC_SIZE = "По батькові має бути не довшим за 255 символів";

    private PersonRequests() {}

    /** The full wanted data: an absent optional field is cleared. */
    record Save(
            @NotNull(message = SURNAME_SIZE) @Size(min = 1, max = 255, message = SURNAME_SIZE) String surname,
            @NotNull(message = NAME_SIZE) @Size(min = 1, max = 255, message = NAME_SIZE) String name,
            @Size(max = 255, message = PATRONYMIC_SIZE) String patronymic,
            @JsonProperty("birth_date") @BirthDate LocalDate birthDate) {
        Save {
            surname = surname == null ? null : surname.strip();
            name = name == null ? null : name.strip();
            patronymic = patronymic == null || patronymic.isBlank() ? null : patronymic.strip();
        }
    }
}
