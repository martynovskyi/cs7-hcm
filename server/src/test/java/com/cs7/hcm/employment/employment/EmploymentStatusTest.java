package com.cs7.hcm.employment.employment;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class EmploymentStatusTest {

    @ParameterizedTest
    @CsvSource({
        "          ,           , CURRENT",
        "          , 2026-06-15, CURRENT",
        "          , 2026-06-14, ENDED",
        "2026-06-16,           , UPCOMING",
        "2026-06-15,           , CURRENT",
        "2026-01-01, 2026-06-16, CURRENT",
        "2026-01-01, 2026-06-15, CURRENT",
        "2026-01-01, 2026-06-14, ENDED",
    })
    void dependsOnTheDates(LocalDate start, LocalDate end, EmploymentStatus expected) {
        assertThat(EmploymentStatus.of(new Period(start, end), LocalDate.of(2026, 6, 15))).isEqualTo(expected);
    }
}
