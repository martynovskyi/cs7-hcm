package com.cs7.hcm.employment.employment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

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

    @Mock VacationBalanceRepository balances;
    @InjectMocks VacationBalanceReportService service;

    private static Employment employment(String surname, String name, String patronymic, String... positions) {
        Person person = mock(Person.class);
        given(person.getSurname()).willReturn(surname);
        given(person.getName()).willReturn(name);
        given(person.getPatronymic()).willReturn(patronymic);
        Employment employment = new Employment(person, 1);
        for (String title : positions) {
            Position position = mock(Position.class);
            given(position.getName()).willReturn(title);
            employment.getPositions().add(position(employment, position, null));
        }
        return employment;
    }

    private static EmploymentPosition position(Employment employment, Position position, LocalDate end) {
        return new EmploymentPosition(employment, new Assignment(position, null, 50, new Period(null, end)), 1);
    }

    private static VacationBalance balance(Employment employment, int year, int days) {
        VacationBalance balance = new VacationBalance(employment, 1);
        balance.change(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31), days, 1);
        return balance;
    }

    @Test
    void addsUpTheBalancesOfEachEmployment() {
        Employment first = employment("Іваненко", "Олена", "Петрівна", "Бухгалтер", "Юрист", "Бухгалтер");
        Employment second = employment("Коваль", "Іван", null, "Викладач");
        // A former position is left out.
        second.getPositions().add(position(second, mock(Position.class), TODAY.minusDays(1)));
        given(balances.listUnusedOfCurrent(TODAY))
                .willReturn(List.of(balance(first, 2024, 5), balance(first, 2025, 9), balance(second, 2025, 3)));

        assertThat(service.rows(TODAY)).containsExactly(
                new VacationBalanceReportPdf.Row("Іваненко Олена Петрівна", "Бухгалтер, Юрист", 14),
                new VacationBalanceReportPdf.Row("Коваль Іван", "Викладач", 3));
    }

    @Test
    void createsAPdfAlsoWhenNobodyHasDaysLeft() {
        given(balances.listUnusedOfCurrent(any())).willReturn(List.of());

        assertThat(new String(service.create(), StandardCharsets.ISO_8859_1)).startsWith("%PDF-");
    }
}
