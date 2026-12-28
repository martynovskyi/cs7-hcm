package com.cs7.hcm.employment.employment;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** JSON bodies accepted by the positions API. */
final class PositionRequests {

    private static final String NAME_SIZE = "Назва має містити від 1 до 255 символів";
    private static final String REQUIRED = "Некоректний запит";

    private PositionRequests() {}

    record Save(@NotNull(message = NAME_SIZE) @Size(min = 1, max = 255, message = NAME_SIZE) String name) {
        Save {
            name = name == null ? null : name.strip();
        }
    }

    record UpdateStatus(
            @NotNull(message = REQUIRED) @Pattern(regexp = "active|inactive", message = REQUIRED) String status) {}
}
