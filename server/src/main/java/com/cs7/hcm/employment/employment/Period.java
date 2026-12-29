package com.cs7.hcm.employment.employment;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Days from the first to the last one, both included.
 *
 * @param start null when it is not known: any earlier day may belong to the period
 * @param end null when it is not known
 */
public record Period(LocalDate start, LocalDate end) {

    /** Whether they share at least one day. */
    boolean overlaps(Period other) {
        return (start == null || other.end == null || !start.isAfter(other.end))
                && (end == null || other.start == null || !end.isBefore(other.start));
    }

    boolean isSameStart(Period other) {
        return Objects.equals(start, other.start);
    }
}
