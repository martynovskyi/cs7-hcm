package com.cs7.hcm.employment.employment;

import com.cs7.hcm.shared.CsvTable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** JSON bodies accepted by the positions import API. */
final class PositionImportRequests {

    private static final String REQUIRED = "Некоректний запит";

    private PositionImportRequests() {}

    record Confirm(
            @NotEmpty(message = REQUIRED) @Size(max = CsvTable.MAX_ROWS, message = REQUIRED)
                    List<PositionRequests.@NotNull(message = REQUIRED) @Valid Save> rows) {}
}
