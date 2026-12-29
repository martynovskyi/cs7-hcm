package com.cs7.hcm.employment.department;

import com.cs7.hcm.shared.CsvTable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** JSON bodies accepted by the departments import API. */
final class DepartmentImportRequests {

    private static final String REQUIRED = "Некоректний запит";

    private DepartmentImportRequests() {}

    record Confirm(
            @NotEmpty(message = REQUIRED) @Size(max = CsvTable.MAX_ROWS, message = REQUIRED)
                    List<DepartmentRequests.@NotNull(message = REQUIRED) @Valid Save> rows) {}
}
