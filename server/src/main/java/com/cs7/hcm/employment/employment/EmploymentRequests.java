package com.cs7.hcm.employment.employment;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

/** JSON bodies accepted by the employments API. */
final class EmploymentRequests {

    private static final String REQUIRED = "Некоректний запит";
    private static final String POSITIONS_SIZE = "Вкажіть від 1 до 10 посад";
    private static final String FTE_RANGE = "Ставка має бути цілим числом від 1 до 200 %";

    private EmploymentRequests() {}

    /**
     * The full wanted data: the positions replace the current ones, and an absent date is cleared.
     * EmploymentService checks the dates and that no position is repeated in the same department and period.
     */
    record Save(
            @NotNull(message = POSITIONS_SIZE) @Size(min = 1, max = 10, message = POSITIONS_SIZE)
                    List<@NotNull(message = REQUIRED) @Valid PositionInput> positions) {}

    /**
     * @param departmentId null when it is not known
     * @param fte percent of a full-time job
     * @param startDate null when it is not known
     * @param endDate the last day in the position; null while it is not known
     */
    record PositionInput(
            @JsonProperty("position_id") @NotNull(message = "Оберіть посаду") Integer positionId,
            @JsonProperty("department_id") Integer departmentId,
            @NotNull(message = FTE_RANGE) @Min(value = 1, message = FTE_RANGE) @Max(value = 200, message = FTE_RANGE)
                    Integer fte,
            @JsonProperty("start_date") LocalDate startDate,
            @JsonProperty("end_date") LocalDate endDate) {}
}
