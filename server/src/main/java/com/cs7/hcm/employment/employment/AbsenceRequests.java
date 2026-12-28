package com.cs7.hcm.employment.employment;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;

/** JSON bodies accepted by the days off API. AbsenceService checks the periods. */
final class AbsenceRequests {

    private static final String TYPE = "Оберіть вид відсутності";
    private static final String START = "Вкажіть дату початку";
    private static final String END = "Вкажіть дату завершення";
    private static final String ABSENCE_DAYS = "Кількість днів має бути цілим числом від 1";
    private static final String BALANCE_DAYS = "Кількість днів має бути цілим числом від 0 до 366";

    private AbsenceRequests() {}

    record SaveAbsence(
            @NotNull(message = TYPE) @Pattern(regexp = "vacation|sick|unpaid|other", message = TYPE) String type,
            @JsonProperty("start_date") @NotNull(message = START) LocalDate startDate,
            @JsonProperty("end_date") @NotNull(message = END) LocalDate endDate,
            @NotNull(message = ABSENCE_DAYS) @Min(value = 1, message = ABSENCE_DAYS) Integer days) {}

    record SaveBalance(
            @JsonProperty("start_date") @NotNull(message = START) LocalDate startDate,
            @JsonProperty("end_date") @NotNull(message = END) LocalDate endDate,
            @NotNull(message = BALANCE_DAYS)
                    @Min(value = 0, message = BALANCE_DAYS)
                    @Max(value = 366, message = BALANCE_DAYS)
                    Integer days) {}
}
