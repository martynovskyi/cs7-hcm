package com.cs7.hcm.employment.report;

import com.cs7.hcm.employment.absence.AbsenceService;
import com.cs7.hcm.employment.absence.VacationBalance;
import com.cs7.hcm.employment.department.Department;
import com.cs7.hcm.employment.employment.Employment;
import com.cs7.hcm.employment.employment.EmploymentPosition;
import com.cs7.hcm.employment.employment.EmploymentStatus;
import com.cs7.hcm.people.person.Person;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The report on current employees who have unused vacation days. */
@Service
@Transactional(readOnly = true)
public class VacationBalanceReportService {

    private final AbsenceService absences;

    VacationBalanceReportService(AbsenceService absences) {
        this.absences = absences;
    }

    byte[] create() {
        LocalDate today = LocalDate.now();
        return VacationBalanceReportPdf.render(rows(today), today);
    }

    /** One row per employment: a person with two jobs has separate balances for each. */
    List<VacationBalanceReportPdf.Row> rows(LocalDate today) {
        Map<Employment, Integer> totals = new LinkedHashMap<>();
        for (VacationBalance b : absences.listUnusedOfCurrent(today)) {
            totals.merge(b.getEmployment(), b.getDays(), Integer::sum);
        }
        return totals.entrySet().stream()
                .map(e -> new VacationBalanceReportPdf.Row(
                        fullName(e.getKey().getPerson()),
                        positions(e.getKey(), today),
                        departments(e.getKey(), today),
                        e.getValue()))
                .toList();
    }

    private static String fullName(Person p) {
        return Stream.of(p.getSurname(), p.getName(), p.getPatronymic())
                .filter(part -> part != null)
                .collect(Collectors.joining(" "));
    }

    // The same position may be held in two departments, and two positions in the same one.
    private static String positions(Employment e, LocalDate today) {
        return held(e, today).map(p -> p.getPosition().getName()).distinct().collect(Collectors.joining(", "));
    }

    private static String departments(Employment e, LocalDate today) {
        String names = held(e, today)
                .map(EmploymentPosition::getDepartment)
                .filter(Objects::nonNull)
                .map(Department::getName)
                .distinct()
                .collect(Collectors.joining(", "));
        return names.isEmpty() ? "—" : names;
    }

    private static Stream<EmploymentPosition> held(Employment e, LocalDate today) {
        return e.getPositions().stream().filter(p -> p.getStatus(today) == EmploymentStatus.CURRENT);
    }
}
