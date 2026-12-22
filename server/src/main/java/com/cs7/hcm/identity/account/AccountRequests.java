package com.cs7.hcm.identity.account;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** JSON bodies accepted by the accounts API. Optional fields treat "" as absent. */
final class AccountRequests {

    private static final String REQUIRED = "Некоректний запит";
    private static final String LOGIN_SIZE = "Логін має містити від 5 до 32 символів";
    private static final String NAME_SIZE = "Ім'я має бути не довшим за 255 символів";
    private static final String SURNAME_SIZE = "Прізвище має бути не довшим за 255 символів";
    private static final String EMAIL_INVALID = "Некоректний email";
    private static final String EMAIL =
            "(?!\\.)(?!.*\\.\\.)[A-Za-z0-9_'+\\-.]*[A-Za-z0-9_+\\-]@(?:[A-Za-z0-9][A-Za-z0-9\\-]*\\.)+[A-Za-z]{2,}";

    private AccountRequests() {}

    record Create(
            @NotNull(message = LOGIN_SIZE) @Size(min = 5, max = 32, message = LOGIN_SIZE) String login,
            @Password String password,
            @Pattern(regexp = EMAIL, message = EMAIL_INVALID) String email,
            @Size(max = 255, message = NAME_SIZE) String name,
            @Size(max = 255, message = SURNAME_SIZE) String surname) {
        Create {
            login = login == null ? null : login.strip();
            email = optional(email);
            name = optional(name);
            surname = optional(surname);
        }
    }

    record Edit(
            @Pattern(regexp = EMAIL, message = EMAIL_INVALID) String email,
            @Size(max = 255, message = NAME_SIZE) String name,
            @Size(max = 255, message = SURNAME_SIZE) String surname) {
        Edit {
            email = optional(email);
            name = optional(name);
            surname = optional(surname);
        }
    }

    record ChangePassword(@Password String password) {}

    record ChangeMyPassword(
            @NotEmpty(message = "Поточний пароль обов'язковий") String currentPassword, @Password String password) {}

    record UpdateRoles(@NotNull(message = REQUIRED) List<@NotNull(message = REQUIRED) Integer> roleIds) {}

    record UpdateStatus(
            @NotNull(message = REQUIRED) @Pattern(regexp = "active|disabled", message = REQUIRED) String status) {}

    private static String optional(String value) {
        return value == null || value.isEmpty() ? null : value.strip();
    }
}
