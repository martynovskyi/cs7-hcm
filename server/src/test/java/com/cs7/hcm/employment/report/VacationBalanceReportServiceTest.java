package com.cs7.hcm.employment.report;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.cs7.hcm.employment.absence.AbsenceService;
import com.cs7.hcm.employment.absence.VacationBalance;
import com.cs7.hcm.employment.department.Department;
import com.cs7.hcm.employment.employment.Employment;
import com.cs7.hcm.employment.employment.EmploymentFixture;
import com.cs7.hcm.employment.position.Position;
import com.cs7.hcm.people.person.Person;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VacationBalanceReportServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);

    @Mock AbsenceService absences;
    @InjectMocks VacationBalanceReportService service;

    private static Employment employment(String surname, String name, String patronymic) {
        Person person = mock(Person.class);
        given(person.getSurname()).willReturn(surname);
        given(person.getName()).willReturn(name);
        given(person.getPatronymic()).willReturn(patronymic);
        return EmploymentFixture.employment(person);
    }

    private static void addPosition(Employment employment, String title, String department) {
        Position position = mock(Position.class);
        given(position.getName()).willReturn(title);
        EmploymentFixture.addPosition(
                employment, position, department == null ? null : new Department(department, null, 1), null, null);
    }

    private static VacationBalance balance(Employment employment, int days) {
        VacationBalance balance = mock(VacationBalance.class);
        given(balance.getEmployment()).willReturn(employment);
        given(balance.getDays()).willReturn(days);
        return balance;
    }

    @Test
    void addsUpTheBalancesOfEachEmployment() {
        Employment first = employment("Іваненко", "Олена", "Петрівна");
        addPosition(first, "Бухгалтер", "Бухгалтерія");
        addPosition(first, "Юрист", null);
        addPosition(first, "Бухгалтер", "Деканат");
        addPosition(first, "Касир", "Бухгалтерія");
        Employment second = employment("Коваль", "Іван", null);
        addPosition(second, "Викладач", null);
        // A former position is left out, together with its department.
        EmploymentFixture.addPosition(
                second, mock(Position.class), new Department("Архів", null, 1), null, TODAY.minusDays(1));
        List<VacationBalance> unused = List.of(balance(first, 5), balance(first, 9), balance(second, 3));
        given(absences.listUnusedOfCurrent(TODAY)).willReturn(unused);

        assertThat(service.rows(TODAY)).containsExactly(
                new VacationBalanceReportPdf.Row(
                        "Іваненко Олена Петрівна", "Бухгалтер, Юрист, Касир", "Бухгалтерія, Деканат", 14),
                new VacationBalanceReportPdf.Row("Коваль Іван", "Викладач", "—", 3));
    }

    @Test
    void createsAPdfAlsoWhenNobodyHasDaysLeft() {
        given(absences.listUnusedOfCurrent(any())).willReturn(List.of());

        assertThat(new String(service.create(), StandardCharsets.ISO_8859_1)).startsWith("%PDF-");
    }
}
