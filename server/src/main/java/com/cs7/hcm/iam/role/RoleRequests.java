package com.cs7.hcm.iam.role;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

/** JSON bodies accepted by the roles API. */
final class RoleRequests {

    private static final String REQUIRED = "Некоректний запит";
    private static final String NAME_SIZE = "Назва має містити від 1 до 100 символів";

    private RoleRequests() {}

    /** @param permissions the full wanted set; it replaces the current one */
    record Save(
            @NotNull(message = NAME_SIZE) @Size(min = 1, max = 100, message = NAME_SIZE) String name,
            @NotNull(message = REQUIRED) List<@NotNull(message = REQUIRED) @Valid RolePermission> permissions) {
        Save {
            name = name == null ? null : name.strip();
        }
    }

    record RolePermission(
            @NotNull(message = REQUIRED) String name,
            @NotNull(message = REQUIRED) @Pattern(regexp = "own|all", message = REQUIRED) String scope) {}
}
