package com.cs7.hcm.people.contact;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** JSON bodies accepted by the contacts API. ContactValue checks the value against the type. */
final class ContactRequests {

    private static final String RELATIVE_NAME_SIZE = "Ім'я родича має бути не довшим за 255 символів";
    private static final String KINSHIP_SIZE = "Спорідненість має бути не довшою за 100 символів";
    private static final String TYPE = "Оберіть вид контакту";
    private static final String VALUE_SIZE = "Контакт має містити від 1 до 255 символів";
    private static final String NOTE_SIZE = "Примітка має бути не довшою за 500 символів";

    private ContactRequests() {}

    /**
     * The full wanted data: an absent optional field is cleared.
     *
     * @param relativeName whose contact it is; absent when it is the person's own
     * @param kinship who the relative is to the person
     */
    record Save(
            @JsonProperty("relative_name") @Size(max = 255, message = RELATIVE_NAME_SIZE) String relativeName,
            @Size(max = 100, message = KINSHIP_SIZE) String kinship,
            @NotNull(message = TYPE) @Pattern(regexp = "phone|email|messenger|other", message = TYPE) String type,
            @NotNull(message = VALUE_SIZE) @Size(min = 1, max = 255, message = VALUE_SIZE) String value,
            @Size(max = 500, message = NOTE_SIZE) String note,
            @JsonProperty("is_primary") Boolean isPrimary) {
        Save {
            relativeName = optional(relativeName);
            kinship = optional(kinship);
            value = value == null ? null : value.strip();
            note = optional(note);
            isPrimary = Boolean.TRUE.equals(isPrimary);
        }
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }
}
