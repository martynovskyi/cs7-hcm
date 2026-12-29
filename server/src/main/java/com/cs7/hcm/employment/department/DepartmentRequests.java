package com.cs7.hcm.employment.department;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** JSON bodies accepted by the departments API. */
final class DepartmentRequests {

    private static final String NAME_SIZE = "Назва має містити від 1 до 255 символів";
    private static final String REQUIRED = "Некоректний запит";

    private DepartmentRequests() {}

    record Save(
            @NotNull(message = NAME_SIZE) @Size(min = 1, max = 255, message = NAME_SIZE) String name,
            @JsonProperty("short_name") @Size(max = 50, message = "Скорочення має містити до 50 символів")
                    String shortName) {
        Save {
            name = name == null ? null : name.strip();
            shortName = shortName == null || shortName.isBlank() ? null : shortName.strip();
        }
    }

    record UpdateStatus(
            @NotNull(message = REQUIRED) @Pattern(regexp = "active|inactive", message = REQUIRED) String status) {}
}
