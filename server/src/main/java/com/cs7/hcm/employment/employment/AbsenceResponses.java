package com.cs7.hcm.employment.employment;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.List;

/** JSON bodies returned by the days off API. */
final class AbsenceResponses {

    private AbsenceResponses() {}

    /** Everything about the days off of one employment. */
    record Overview(List<Balance> balances, List<Summary> absences) {}

    record Summary(
            int id,
            AbsenceType type,
            @JsonProperty("start_date") LocalDate startDate,
            @JsonProperty("end_date") LocalDate endDate,
            int days) {
        static Summary of(Absence a) {
            return new Summary(a.getId(), a.getType(), a.getStartDate(), a.getEndDate(), a.getDays());
        }
    }

    record Balance(
            int id,
            @JsonProperty("start_date") LocalDate startDate,
            @JsonProperty("end_date") LocalDate endDate,
            int days) {
        static Balance of(VacationBalance b) {
            return new Balance(b.getId(), b.getStartDate(), b.getEndDate(), b.getDays());
        }
    }
}
