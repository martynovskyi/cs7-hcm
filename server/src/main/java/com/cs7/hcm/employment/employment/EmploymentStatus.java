package com.cs7.hcm.employment.employment;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.LocalDate;
import java.util.Locale;

/** Where an employment is in time. Worked out from its dates, never stored. */
enum EmploymentStatus {
    UPCOMING,
    CURRENT,
    ENDED;

    /**
     * The end date is the last day of work, so on that day the employment is still current. One with an
     * unknown start date is taken as already started.
     */
    static EmploymentStatus of(LocalDate start, LocalDate end, LocalDate today) {
        if (start != null && start.isAfter(today)) return UPCOMING;
        return end != null && end.isBefore(today) ? ENDED : CURRENT;
    }

    @JsonValue
    String value() {
        return name().toLowerCase(Locale.ROOT);
    }
}
