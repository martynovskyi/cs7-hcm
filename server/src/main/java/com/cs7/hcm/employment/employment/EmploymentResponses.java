package com.cs7.hcm.employment.employment;

import com.cs7.hcm.employment.department.DepartmentResponses;
import com.cs7.hcm.employment.position.PositionResponses;
import com.cs7.hcm.people.person.Person;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.List;

/** JSON bodies returned by the employments API. */
final class EmploymentResponses {

    private EmploymentResponses() {}

    record PersonName(int id, String surname, String name, String patronymic) {
        static PersonName of(Person p) {
            return new PersonName(p.getId(), p.getSurname(), p.getName(), p.getPatronymic());
        }
    }

    /** @param department null when it is not known */
    record PositionInfo(
            PositionResponses.Summary position,
            DepartmentResponses.Summary department,
            int fte,
            @JsonProperty("start_date") LocalDate startDate,
            @JsonProperty("end_date") LocalDate endDate,
            EmploymentStatus status) {
        static PositionInfo of(EmploymentPosition p, LocalDate today) {
            return new PositionInfo(
                    PositionResponses.Summary.of(p.getPosition()),
                    p.getDepartment() == null ? null : DepartmentResponses.Summary.of(p.getDepartment()),
                    p.getFte(),
                    p.getPeriod().start(),
                    p.getPeriod().end(),
                    p.getStatus(today));
        }
    }

    /** The dates and the status are worked out from the positions. */
    record Summary(
            int id,
            PersonName person,
            List<PositionInfo> positions,
            @JsonProperty("start_date") LocalDate startDate,
            @JsonProperty("end_date") LocalDate endDate,
            EmploymentStatus status) {
        static Summary of(Employment e) {
            LocalDate today = LocalDate.now();
            Period period = e.getPeriod();
            return new Summary(
                    e.getId(),
                    PersonName.of(e.getPerson()),
                    e.getPositions().stream().map(p -> PositionInfo.of(p, today)).toList(),
                    period.start(),
                    period.end(),
                    e.getStatus(today));
        }
    }

    record PageOf(List<Summary> data, long total, int page, int limit) {}
}
