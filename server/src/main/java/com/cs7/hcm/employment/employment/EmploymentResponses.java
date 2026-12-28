package com.cs7.hcm.employment.employment;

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
    record PositionInfo(PositionResponses.Summary position, DepartmentResponses.Summary department, int fte) {
        static PositionInfo of(EmploymentPosition p) {
            return new PositionInfo(
                    PositionResponses.Summary.of(p.getPosition()),
                    p.getDepartment() == null ? null : DepartmentResponses.Summary.of(p.getDepartment()),
                    p.getFte());
        }
    }

    record Summary(
            int id,
            PersonName person,
            List<PositionInfo> positions,
            @JsonProperty("start_date") LocalDate startDate,
            @JsonProperty("end_date") LocalDate endDate,
            EmploymentStatus status) {
        static Summary of(Employment e) {
            return new Summary(
                    e.getId(),
                    PersonName.of(e.getPerson()),
                    e.getPositions().stream().map(PositionInfo::of).toList(),
                    e.getStartDate(),
                    e.getEndDate(),
                    EmploymentStatus.of(e.getStartDate(), e.getEndDate(), LocalDate.now()));
        }
    }

    record PageOf(List<Summary> data, long total, int page, int limit) {}
}
