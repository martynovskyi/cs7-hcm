package com.cs7.hcm.people.person;

import com.cs7.hcm.shared.CsvTable;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** JSON bodies accepted by the people import API. */
final class PersonImportRequests {

    private static final String REQUIRED = "Некоректний запит";

    private PersonImportRequests() {}

    record Confirm(
            @NotEmpty(message = REQUIRED) @Size(max = CsvTable.MAX_ROWS, message = REQUIRED)
                    List<@NotNull(message = REQUIRED) @Valid Row> rows) {}

    /** @param personId the existing person to update; absent to create a new one */
    record Row(
            @JsonProperty("person_id") Integer personId,
            @NotNull(message = REQUIRED) @Valid PersonRequests.Save person) {}
}
