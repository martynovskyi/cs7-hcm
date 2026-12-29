package com.cs7.hcm.employment.employment;

import com.fasterxml.jackson.annotation.JsonValue;
import java.time.LocalDate;
import java.util.Locale;

/**
 * Where a position of an employment, or the whole employment, is in time. Worked out from the dates, never
 * stored. An employment has the first of these that any of its positions has.
 */
public enum EmploymentStatus {
    CURRENT,
    UPCOMING,
    ENDED;

    /**
     * The end date is the last day of work, so that day is still current. One with an
     * unknown start date is taken as already started.
     */
    static EmploymentStatus of(Period period, LocalDate today) {
        if (period.start() != null && period.start().isAfter(today)) return UPCOMING;
        return period.end() != null && period.end().isBefore(today) ? ENDED : CURRENT;
    }

    @JsonValue
    String value() {
        return name().toLowerCase(Locale.ROOT);
    }
}
