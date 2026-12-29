package com.cs7.hcm.employment.employment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.employment.department.Department;
import com.cs7.hcm.employment.department.DepartmentResponses;
import com.cs7.hcm.employment.department.DepartmentService;
import com.cs7.hcm.employment.position.Position;
import com.cs7.hcm.employment.position.PositionResponses;
import com.cs7.hcm.employment.position.PositionService;
import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.people.person.Person;
import com.cs7.hcm.people.person.PersonService;
import com.cs7.hcm.shared.ActiveStatus;
import com.cs7.hcm.shared.PageQuery;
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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmploymentServiceTest {

    private static final int ACTOR = 7;
    private static final LocalDate START = LocalDate.of(2020, 1, 1);
    private static final LocalDate END = LocalDate.of(2020, 12, 31);

    @Mock EmploymentRepository employments;
    @Mock PositionService positionService;
    @Mock DepartmentService departmentService;
    @Mock PersonService people;
    @InjectMocks EmploymentService service;

    private final Person person = mock(Person.class);
    private final Position accountant = position(3, "Бухгалтер");
    private final Position lawyer = position(4, "Юрист");
    private final Department office = department(6, "Канцелярія");
    private final Department finance = department(8, "Фінансовий відділ");
    private Employment existing;

    private static Position position(int id, String name) {
        Position position = new Position(name, 1);
        ReflectionTestUtils.setField(position, "id", id);
        return position;
    }

    private static Department department(int id, String name) {
        Department department = new Department(name, null, 1);
        ReflectionTestUtils.setField(department, "id", id);
        return department;
    }

    private static EmploymentRequests.PositionInput job(
            int positionId, Integer departmentId, int fte, LocalDate start, LocalDate end) {
        return new EmploymentRequests.PositionInput(positionId, departmentId, fte, start, end);
    }

    private static EmploymentRequests.PositionInput job(int positionId, Integer departmentId, int fte) {
        return job(positionId, departmentId, fte, START, END);
    }

    private static EmploymentRequests.Save input(int positionId, LocalDate start, LocalDate end) {
        return input(job(positionId, null, 50, start, end));
    }

    private static EmploymentRequests.Save input(EmploymentRequests.PositionInput... positions) {
        return new EmploymentRequests.Save(List.of(positions));
    }

    private static EmploymentResponses.PositionInfo info(int positionId, String name, int fte) {
        return info(positionId, name, null, fte, END, EmploymentStatus.ENDED);
    }

    private static EmploymentResponses.PositionInfo info(
            int positionId, String name, DepartmentResponses.Summary department, int fte, LocalDate end,
            EmploymentStatus status) {
        return new EmploymentResponses.PositionInfo(
                new PositionResponses.Summary(positionId, name, ActiveStatus.ACTIVE), department, fte, START, end, status);
    }

    @BeforeEach
    void setUp() {
        given(person.getId()).willReturn(5);
        given(person.getSurname()).willReturn("Петренко");
        given(person.getName()).willReturn("Іван");
        existing = new Employment(person, 1);
        existing.setPositions(List.of(new Assignment(accountant, null, 100, new Period(START, END))), 1);
        ReflectionTestUtils.setField(existing, "id", 10);

        given(people.get(5)).willReturn(person);
        given(people.get(9)).willThrow(new AppException(HttpStatus.NOT_FOUND, ErrorCode.PERSON_NOT_FOUND));
        given(positionService.require(3)).willReturn(accountant);
        given(positionService.require(4)).willReturn(lawyer);
        given(departmentService.require(6)).willReturn(office);
        given(departmentService.require(8)).willReturn(finance);
        given(employments.findById(10)).willReturn(Optional.of(existing));
        given(employments.listByPerson(5)).willReturn(List.of(existing));
        given(employments.save(any())).willAnswer(call -> {
            ReflectionTestUtils.setField(call.<Employment>getArgument(0), "id", 11);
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
    void listPassesTheFilterAndWrapsTheSearchTerm() {
        var all = EmploymentListQuery.of(new PageQuery(2, 10, null), null, null, null);
        var found = EmploymentListQuery.of(new PageQuery(1, 10, "ів"), "ended", null, null);
        PageRequest second = PageRequest.of(1, 10, all.sort());
        given(employments.search(eq("%"), eq("all"), any(), eq(second)))
                .willReturn(new PageImpl<>(List.of(existing), second, 11));
        given(employments.search(eq("%ів%"), eq("ended"), any(), any())).willReturn(new PageImpl<>(List.of()));

        var row = new EmploymentResponses.Summary(
                10, new EmploymentResponses.PersonName(5, "Петренко", "Іван", null),
                List.of(info(3, "Бухгалтер", 100)), START, END, EmploymentStatus.ENDED);
        assertThat(service.list(all)).isEqualTo(new EmploymentResponses.PageOf(List.of(row), 11, 2, 10));
        assertThat(service.list(found).data()).isEmpty();
        assertThat(service.listByPerson(5)).containsExactly(row);
        assertThat(service.get(10)).isEqualTo(row);
    }

    @Test
    void createHiresAPerson() {
        var created = service.create(5, input(4, START, null), ACTOR);

        assertThat(created.id()).isEqualTo(11);
        assertThat(created.person().id()).isEqualTo(5);
        assertThat(created.positions()).containsExactly(info(4, "Юрист", null, 50, null, EmploymentStatus.CURRENT));
        assertThat(created.startDate()).isEqualTo(START);
        assertThat(created.endDate()).isNull();
        assertThat(created.status()).isEqualTo(EmploymentStatus.CURRENT);
    }

    @Test
    void updateReplacesEverythingAndIgnoresItsOwnPeriod() {
        service.update(10, input(3, START.plusDays(1), null), ACTOR);
        assertThat(existing.getPeriod()).isEqualTo(new Period(START.plusDays(1), null));
        assertThat(existing.getPositions().getFirst().getFte()).isEqualTo(50);

        service.update(10, input(4, START, END), ACTOR);
        assertThat(existing.getPositions()).extracting(EmploymentPosition::getPosition).containsExactly(lawyer);
        assertThat(existing.getCreatedBy()).isEqualTo(1);
        assertThat(existing.getUpdatedBy()).isEqualTo(ACTOR);
    }

    @Test
    void oneEmploymentMaySplitTheTimeBetweenJobs() {
        var accountantHalf = job(3, null, 50);
        var lawyerHalf = job(4, null, 50);
        var updated = service.update(10, input(lawyerHalf, accountantHalf), ACTOR);

        // The position that stays keeps its place and author.
        assertThat(updated.positions()).containsExactly(info(3, "Бухгалтер", 50), info(4, "Юрист", 50));
        assertThat(existing.getPositions()).extracting(EmploymentPosition::getCreatedBy).containsExactly(1, ACTOR);
        assertThat(existing.getPositions()).extracting(EmploymentPosition::getUpdatedBy).containsOnly(ACTOR);

        assertFails(() -> service.create(5, input(lawyerHalf), ACTOR),
                HttpStatus.CONFLICT, ErrorCode.EMPLOYMENT_OVERLAPS);
        assertFails(() -> service.update(10, input(lawyerHalf, lawyerHalf), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.EMPLOYMENT_POSITION_REPEATED);
    }

    @Test
    void positionsMayFollowEachOther() {
        LocalDate today = LocalDate.now();
        var before = job(3, null, 100, START, END);
        var now = job(4, null, 100, END.plusDays(1), null);
        var updated = service.update(10, input(before, now), ACTOR);

        // The dates and the status of the employment come from its positions.
        assertThat(updated.startDate()).isEqualTo(START);
        assertThat(updated.endDate()).isNull();
        assertThat(updated.status()).isEqualTo(EmploymentStatus.CURRENT);
        assertThat(updated.positions()).extracting(EmploymentResponses.PositionInfo::status)
                .containsExactly(EmploymentStatus.ENDED, EmploymentStatus.CURRENT);
        // What did not change keeps its author.
        assertThat(existing.getPositions()).extracting(EmploymentPosition::getCreatedBy).containsExactly(1, ACTOR);

        // Between two positions: waiting for the next one.
        var later = service.update(10, input(before, job(4, null, 100, today.plusDays(1), today.plusDays(9))), ACTOR);
        assertThat(later.status()).isEqualTo(EmploymentStatus.UPCOMING);
        assertThat(later.endDate()).isEqualTo(today.plusDays(9));

        var unknown = service.update(10, input(before, job(4, null, 100, null, END)), ACTOR);
        assertThat(unknown.startDate()).isNull();
        assertThat(unknown.status()).isEqualTo(EmploymentStatus.ENDED);
    }

    @Test
    void theSamePositionMayBeHeldAgainLater() {
        var again = job(3, null, 50, END.plusDays(1), null);
        service.update(10, input(job(3, null, 100), again), ACTOR);
        assertThat(existing.getPositions()).hasSize(2);
        EmploymentPosition second = existing.getPositions().getLast();

        // Removing the earlier one does not touch the later one.
        service.update(10, input(again), 1);
        assertThat(existing.getPositions()).containsExactly(second);
        assertThat(second.getUpdatedBy()).isEqualTo(ACTOR);

        assertFails(() -> service.update(10, input(job(3, null, 100), job(3, null, 50, END, null)), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.EMPLOYMENT_POSITION_REPEATED);
    }

    @Test
    void changingTheDepartmentKeepsTheRecordInItsPlace() {
        service.update(10, input(job(3, null, 50), job(4, null, 50)), 1);
        var updated = service.update(10, input(job(4, null, 50), job(3, 6, 50)), ACTOR);

        assertThat(updated.positions()).containsExactly(
                info(3, "Бухгалтер", new DepartmentResponses.Summary(6, "Канцелярія", null, ActiveStatus.ACTIVE), 50,
                        END, EmploymentStatus.ENDED),
                info(4, "Юрист", 50));
        assertThat(existing.getPositions()).extracting(EmploymentPosition::getCreatedBy).containsOnly(1);
        assertThat(existing.getPositions()).extracting(EmploymentPosition::getUpdatedBy).containsExactly(ACTOR, 1);
    }

    @Test
    void removingOneOfTwoDepartmentsLeavesTheOther() {
        service.update(10, input(job(3, 6, 50), job(3, 8, 50)), ACTOR);
        assertThat(existing.getPositions()).extracting(EmploymentPosition::getDepartment)
                .containsExactly(office, finance);
        service.update(10, input(job(3, 8, 100)), ACTOR);
        assertThat(existing.getPositions()).extracting(EmploymentPosition::getDepartment).containsExactly(finance);
    }

    @Test
    void anInactivePositionCanBeKeptButNotChosen() {
        ReflectionTestUtils.setField(accountant, "status", ActiveStatus.INACTIVE);

        // Kept, also in another department.
        service.update(10, input(job(3, 6, 50, START, END.minusDays(1))), ACTOR);
        assertThat(existing.getPositions()).extracting(EmploymentPosition::getPosition).containsExactly(accountant);

        assertFails(() -> service.create(5, input(3, END.plusDays(1), null), ACTOR),
                HttpStatus.CONFLICT, ErrorCode.POSITION_INACTIVE);
        service.update(10, input(4, START, END), ACTOR);
        assertFails(() -> service.update(10, input(3, START, END), ACTOR),
                HttpStatus.CONFLICT, ErrorCode.POSITION_INACTIVE);
    }

    @Test
    void anInactiveDepartmentCanBeKeptButNotChosen() {
        service.update(10, input(job(3, 6, 50)), ACTOR);
        ReflectionTestUtils.setField(office, "status", ActiveStatus.INACTIVE);

        // Kept, also with another position.
        service.update(10, input(job(3, 6, 50, START, END.minusDays(1))), ACTOR);
        service.update(10, input(job(4, 6, 50)), ACTOR);
        assertThat(existing.getPositions()).extracting(EmploymentPosition::getDepartment).containsExactly(office);

        assertFails(() -> service.create(5, input(job(3, 6, 50, END.plusDays(1), null)), ACTOR),
                HttpStatus.CONFLICT, ErrorCode.DEPARTMENT_INACTIVE);
        service.update(10, input(job(3, 8, 50)), ACTOR);
        assertFails(() -> service.update(10, input(job(3, 6, 50)), ACTOR),
                HttpStatus.CONFLICT, ErrorCode.DEPARTMENT_INACTIVE);
    }

    @Test
    void theSamePositionInAnotherDepartmentIsAnotherJob() {
        service.update(10, input(job(3, 6, 50)), ACTOR);

        assertThat(service.create(5, input(job(3, 8, 50)), ACTOR).id()).isEqualTo(11);
        assertThat(service.create(5, input(job(3, null, 50)), ACTOR).id()).isEqualTo(11);
        assertFails(() -> service.create(5, input(job(3, 6, 50)), ACTOR),
                HttpStatus.CONFLICT, ErrorCode.EMPLOYMENT_OVERLAPS);
        assertFails(() -> service.create(5, input(job(4, 6, 50), job(4, 6, 20)), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.EMPLOYMENT_POSITION_REPEATED);
    }

    @ParameterizedTest
    @CsvSource({
        "          ,           , true",
        "          , 2020-01-01, true",
        "          , 2019-12-31, false",
        "2019-01-01,           , true",
        "2019-01-01, 2020-01-01, true",
        "2020-12-31,           , true",
        "2020-03-01, 2020-04-01, true",
        "2019-01-01, 2019-12-31, false",
        "2021-01-01,           , false",
    })
    void theSameJobCannotOverlapItself(LocalDate start, LocalDate end, boolean overlaps) {
        if (overlaps) {
            assertFails(() -> service.create(5, input(3, start, end), ACTOR),
                    HttpStatus.CONFLICT, ErrorCode.EMPLOYMENT_OVERLAPS);
        } else {
            assertThat(service.create(5, input(3, start, end), ACTOR).id()).isEqualTo(11);
        }
        // Another job at the same time is fine.
        assertThat(service.create(5, input(4, start, end), ACTOR).id()).isEqualTo(11);
    }

    @Test
    void anUnknownStartDateOverlapsEverythingBeforeTheEnd() {
        service.update(10, input(3, null, END), ACTOR);
        assertFails(() -> service.create(5, input(3, null, START), ACTOR),
                HttpStatus.CONFLICT, ErrorCode.EMPLOYMENT_OVERLAPS);
        assertThat(service.create(5, input(3, END.plusDays(1), null), ACTOR).id()).isEqualTo(11);
    }

    @Test
    void rejectsImpossibleDates() {
        assertFails(() -> service.create(5, input(4, START, START.minusDays(1)), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.EMPLOYMENT_END_BEFORE_START);
        assertFails(() -> service.update(10, input(4, LocalDate.of(1899, 12, 31), null), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.EMPLOYMENT_DATE_TOO_EARLY);
        assertFails(() -> service.create(5, input(4, null, LocalDate.of(202, 1, 1)), ACTOR),
                HttpStatus.BAD_REQUEST, ErrorCode.EMPLOYMENT_DATE_TOO_EARLY);
        assertThat(service.create(5, input(4, START, START), ACTOR).id()).isEqualTo(11);
    }

    @Test
    void deletes() {
        service.delete(10, ACTOR);
        verify(employments).delete(existing);

        willThrow(new DataIntegrityViolationException("fk")).given(employments).flush();
        assertFails(() -> service.delete(10, ACTOR), HttpStatus.CONFLICT, ErrorCode.EMPLOYMENT_IN_USE);
    }

    @Test
    void unknownPeopleAndEmploymentsAre404() {
        assertFails(() -> service.get(99), HttpStatus.NOT_FOUND, ErrorCode.EMPLOYMENT_NOT_FOUND);
        assertFails(() -> service.listByPerson(9), HttpStatus.NOT_FOUND, ErrorCode.PERSON_NOT_FOUND);
        assertFails(() -> service.create(9, input(3, START, null), ACTOR),
                HttpStatus.NOT_FOUND, ErrorCode.PERSON_NOT_FOUND);
        assertFails(() -> service.update(99, input(3, START, null), ACTOR),
                HttpStatus.NOT_FOUND, ErrorCode.EMPLOYMENT_NOT_FOUND);
        assertFails(() -> service.delete(99, ACTOR), HttpStatus.NOT_FOUND, ErrorCode.EMPLOYMENT_NOT_FOUND);
        verify(employments, never()).delete(any());
    }
}
