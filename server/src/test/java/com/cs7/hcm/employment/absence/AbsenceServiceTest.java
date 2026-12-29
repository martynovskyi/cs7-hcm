package com.cs7.hcm.employment.absence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.employment.employment.Employment;
import com.cs7.hcm.employment.employment.EmploymentFixture;
import com.cs7.hcm.employment.employment.EmploymentService;
import com.cs7.hcm.employment.position.Position;
import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.people.person.Person;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AbsenceServiceTest {

    private static final int ACTOR = 7;
    private static final LocalDate HIRED = LocalDate.of(2025, 3, 1);
    private static final LocalDate LEFT = LocalDate.of(2026, 12, 31);

    @Mock AbsenceRepository absences;
    @Mock VacationBalanceRepository balances;
    @Mock EmploymentService employmentService;
    @InjectMocks AbsenceService service;

    private final Employment employment = EmploymentFixture.employment(mock(Person.class));
    private final Absence june = new Absence(employment, 1);
    private final VacationBalance year = new VacationBalance(employment, 1);

    private static void addWorked(Employment employment, LocalDate start, LocalDate end) {
        EmploymentFixture.addPosition(employment, mock(Position.class), null, start, end);
    }

    private static LocalDate date(String value) {
        return LocalDate.parse(value);
    }

    private static AbsenceRequests.SaveAbsence off(String start, String end, int days) {
        return new AbsenceRequests.SaveAbsence("vacation", date(start), date(end), days);
    }

    private static AbsenceRequests.SaveBalance left(String start, String end, int days) {
        return new AbsenceRequests.SaveBalance(date(start), date(end), days);
    }

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(employment, "id", 10);
        addWorked(employment, HIRED, LEFT);
        june.change(AbsenceType.SICK, date("2026-06-10"), date("2026-06-20"), 11, 1);
        ReflectionTestUtils.setField(june, "id", 3);
        year.change(date("2025-01-01"), date("2025-12-31"), 9, 1);
        ReflectionTestUtils.setField(year, "id", 4);

        given(employmentService.require(10)).willReturn(employment);
        given(employmentService.require(99))
                .willThrow(new AppException(HttpStatus.NOT_FOUND, ErrorCode.EMPLOYMENT_NOT_FOUND));
        given(absences.findById(3)).willReturn(Optional.of(june));
        given(balances.findById(4)).willReturn(Optional.of(year));
        given(absences.findAllByEmploymentIdOrderByStartDateDesc(10)).willReturn(List.of(june));
        given(balances.findAllByEmploymentIdOrderByStartDateDesc(10)).willReturn(List.of(year));
        given(absences.save(any())).willAnswer(call -> {
            ReflectionTestUtils.setField(call.<Absence>getArgument(0), "id", 5);
            return call.getArgument(0);
        });
        given(balances.save(any())).willAnswer(call -> {
            ReflectionTestUtils.setField(call.<VacationBalance>getArgument(0), "id", 6);
            return call.getArgument(0);
        });
    }

    private static void assertFails(ThrowingCallable call, HttpStatus status, ErrorCode code) {
        assertThatThrownBy(call).isInstanceOfSatisfying(AppException.class, e -> {
            assertThat(e.status()).isEqualTo(status);
            assertThat(e.code()).isEqualTo(code);
        });
    }

    @Test
    void showsAbsencesAndBalances() {
        var overview = service.overview(10);
        assertThat(overview.absences()).containsExactly(
                new AbsenceResponses.Summary(3, AbsenceType.SICK, date("2026-06-10"), date("2026-06-20"), 11));
        assertThat(overview.balances()).containsExactly(
                new AbsenceResponses.Balance(4, date("2025-01-01"), date("2025-12-31"), 9));
    }

    @Test
    void addsChangesAndDeletesAbsences() {
        // Fewer days than in the period, because of a holiday.
        assertThat(service.createAbsence(10, off("2026-08-20", "2026-08-31", 11), ACTOR)).isEqualTo(
                new AbsenceResponses.Summary(5, AbsenceType.VACATION, date("2026-08-20"), date("2026-08-31"), 11));

        // Its own old period is not in the way.
        var updated = service.updateAbsence(3, off("2026-06-15", "2026-06-25", 11), ACTOR);
        assertThat(updated.type()).isEqualTo(AbsenceType.VACATION);
        assertThat(updated.startDate()).isEqualTo("2026-06-15");
        assertThat(june.getCreatedBy()).isEqualTo(1);
        assertThat(june.getUpdatedBy()).isEqualTo(ACTOR);

        service.deleteAbsence(3, ACTOR);
        verify(absences).delete(june);
    }

    @ParameterizedTest
    @CsvSource({
        "2026-06-01, 2026-06-09, true",
        "2026-06-01, 2026-06-10, false",
        "2026-06-12, 2026-06-13, false",
        "2026-06-20, 2026-06-30, false",
        "2026-06-21, 2026-06-30, true",
    })
    void oneDayHasOnlyOneAbsence(String start, String end, boolean free) {
        if (free) {
            assertThat(service.createAbsence(10, off(start, end, 1), ACTOR).id()).isEqualTo(5);
        } else {
            assertFails(() -> service.createAbsence(10, off(start, end, 1), ACTOR),
                    HttpStatus.CONFLICT, ErrorCode.ABSENCE_OVERLAPS);
            verify(absences, never()).save(any());
        }
    }

    @Test
    void anAbsenceMustFitItsDatesAndTheEmployment() {
        assertFails(() -> service.createAbsence(10, off("2026-08-01", "2026-07-31", 1), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.PERIOD_END_BEFORE_START);
        assertFails(() -> service.createAbsence(10, off("0202-08-01", "2026-08-01", 1), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.PERIOD_TOO_EARLY);
        assertFails(() -> service.createAbsence(10, off("2026-08-01", "2026-08-03", 4), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.ABSENCE_TOO_MANY_DAYS);
        assertFails(() -> service.createAbsence(10, off("2025-02-28", "2025-03-03", 1), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.ABSENCE_OUTSIDE_EMPLOYMENT);
        assertFails(() -> service.updateAbsence(3, off("2026-12-31", "2027-01-01", 1), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.ABSENCE_OUTSIDE_EMPLOYMENT);
        assertThat(service.createAbsence(10, off("2026-12-31", "2026-12-31", 1), ACTOR).id()).isEqualTo(5);
    }

    @Test
    void anUnknownEmploymentDateSetsNoLimit() {
        addWorked(employment, null, null);
        assertThat(service.createAbsence(10, off("2001-01-01", "2001-01-02", 2), ACTOR).id()).isEqualTo(5);
        assertThat(service.createAbsence(10, off("2030-01-01", "2030-01-02", 2), ACTOR).id()).isEqualTo(5);
    }

    @Test
    void addsChangesAndDeletesBalances() {
        assertThat(service.createBalance(10, left("2026-01-01", "2026-12-31", 0), ACTOR)).isEqualTo(
                new AbsenceResponses.Balance(6, date("2026-01-01"), date("2026-12-31"), 0));

        // The period may start before the person was hired.
        assertThat(service.updateBalance(4, left("2025-01-01", "2025-12-31", 14), ACTOR).days()).isEqualTo(14);
        assertThat(year.getUpdatedBy()).isEqualTo(ACTOR);

        service.deleteBalance(4, ACTOR);
        verify(balances).delete(year);
    }

    @Test
    void balancesNeedValidPeriodsThatDoNotOverlap() {
        assertFails(() -> service.createBalance(10, left("2025-12-31", "2026-12-30", 5), ACTOR),
                HttpStatus.CONFLICT, ErrorCode.VACATION_BALANCE_OVERLAPS);
        assertFails(() -> service.createBalance(10, left("2026-12-31", "2026-01-01", 5), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.PERIOD_END_BEFORE_START);
        verify(balances, never()).save(any());
    }

    @Test
    void listsUnusedBalancesOfCurrentEmployments() {
        LocalDate today = date("2026-12-29");
        given(balances.listUnusedOfCurrent(today)).willReturn(List.of(year));

        assertThat(service.listUnusedOfCurrent(today)).containsExactly(year);
    }

    @Test
    void anAbsenceDoesNotChangeTheBalance() {
        service.createAbsence(10, off("2025-07-01", "2025-07-05", 5), ACTOR);
        assertThat(year.getDays()).isEqualTo(9);
    }

    @Test
    void unknownIdsAre404() {
        assertFails(() -> service.overview(99), HttpStatus.NOT_FOUND, ErrorCode.EMPLOYMENT_NOT_FOUND);
        assertFails(() -> service.createAbsence(99, off("2026-08-01", "2026-08-01", 1), ACTOR),
                HttpStatus.NOT_FOUND, ErrorCode.EMPLOYMENT_NOT_FOUND);
        assertFails(() -> service.updateAbsence(8, off("2026-08-01", "2026-08-01", 1), ACTOR),
                HttpStatus.NOT_FOUND, ErrorCode.ABSENCE_NOT_FOUND);
        assertFails(() -> service.deleteBalance(8, ACTOR), HttpStatus.NOT_FOUND, ErrorCode.VACATION_BALANCE_NOT_FOUND);
    }
}
