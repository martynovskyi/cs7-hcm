package com.cs7.hcm.employment.employment;

import com.cs7.hcm.employment.department.DepartmentService;
import com.cs7.hcm.employment.position.PositionService;
import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.people.person.Person;
import com.cs7.hcm.people.person.PersonService;
import com.cs7.hcm.shared.ActiveStatus;
import com.cs7.hcm.shared.PageQuery;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class EmploymentService {

    private static final Logger log = LoggerFactory.getLogger(EmploymentService.class);
    // Catches mistyped years.
    private static final LocalDate EARLIEST_DATE = LocalDate.of(1900, 1, 1);

    private final EmploymentRepository employments;
    private final PositionService positionService;
    private final DepartmentService departmentService;
    private final PersonService people;

    EmploymentService(
            EmploymentRepository employments,
            PositionService positionService,
            DepartmentService departmentService,
            PersonService people) {
        this.employments = employments;
        this.positionService = positionService;
        this.departmentService = departmentService;
        this.people = people;
    }

    @Transactional(readOnly = true)
    EmploymentResponses.PageOf list(EmploymentListQuery query) {
        PageQuery page = query.page();
        Page<Employment> found = employments.search(
                page.search() == null ? "%" : "%" + page.search() + "%",
                query.status(),
                LocalDate.now(),
                PageRequest.of(page.page() - 1, page.limit(), query.sort()));
        return new EmploymentResponses.PageOf(
                found.map(EmploymentResponses.Summary::of).getContent(),
                found.getTotalElements(),
                page.page(),
                page.limit());
    }

    @Transactional(readOnly = true)
    EmploymentResponses.Summary get(int id) {
        return EmploymentResponses.Summary.of(require(id));
    }

    @Transactional(readOnly = true)
    List<EmploymentResponses.Summary> listByPerson(int personId) {
        people.get(personId);
        return employments.listByPerson(personId).stream().map(EmploymentResponses.Summary::of).toList();
    }

    EmploymentResponses.Summary create(int personId, EmploymentRequests.Save input, int createdBy) {
        Person person = people.get(personId);
        List<Assignment> assignments = toAssignments(input);
        requireActive(assignments, List.of());
        requireNoOverlaps(personId, assignments, null);

        Employment employment = new Employment(person, createdBy);
        employment.setPositions(assignments, createdBy);
        employments.save(employment);
        logChange("Employment created", employment.getId(), createdBy);
        return EmploymentResponses.Summary.of(employment);
    }

    EmploymentResponses.Summary update(int id, EmploymentRequests.Save input, int updatedBy) {
        Employment employment = require(id);
        List<Assignment> assignments = toAssignments(input);
        requireActive(assignments, employment.getPositions());
        requireNoOverlaps(employment.getPerson().getId(), assignments, id);

        employment.setPositions(assignments, updatedBy);
        logChange("Employment updated", id, updatedBy);
        return EmploymentResponses.Summary.of(employment);
    }

    void delete(int id, int deletedBy) {
        employments.delete(require(id));
        try {
            employments.flush();
        } catch (DataIntegrityViolationException e) {
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.EMPLOYMENT_IN_USE);
        }
        logChange("Employment deleted", id, deletedBy);
    }

    // Keeps the order of the request.
    private List<Assignment> toAssignments(EmploymentRequests.Save input) {
        List<Assignment> assignments = new ArrayList<>();
        for (EmploymentRequests.PositionInput p : input.positions()) {
            Assignment assignment = new Assignment(
                    positionService.require(p.positionId()),
                    p.departmentId() == null ? null : departmentService.require(p.departmentId()),
                    p.fte(),
                    validPeriod(p.startDate(), p.endDate()));
            if (assignments.stream()
                    .anyMatch(a -> a.isSameJob(assignment) && a.period().overlaps(assignment.period()))) {
                throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.EMPLOYMENT_POSITION_REPEATED);
            }
            assignments.add(assignment);
        }
        return assignments;
    }

    // An employment may keep what has become inactive since, e.g. when the person is dismissed.
    private static void requireActive(List<Assignment> assignments, List<EmploymentPosition> current) {
        for (Assignment a : assignments) {
            if (a.position().getStatus() != ActiveStatus.ACTIVE && current.stream().noneMatch(a::isSamePosition)) {
                throw new AppException(HttpStatus.CONFLICT, ErrorCode.POSITION_INACTIVE);
            }
            if (a.department() != null
                    && a.department().getStatus() != ActiveStatus.ACTIVE
                    && current.stream().noneMatch(a::isSameDepartment)) {
                throw new AppException(HttpStatus.CONFLICT, ErrorCode.DEPARTMENT_INACTIVE);
            }
        }
    }

    private static Period validPeriod(LocalDate start, LocalDate end) {
        if (start != null && start.isBefore(EARLIEST_DATE) || end != null && end.isBefore(EARLIEST_DATE)) {
            throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.EMPLOYMENT_DATE_TOO_EARLY);
        }
        if (start != null && end != null && end.isBefore(start)) {
            throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.EMPLOYMENT_END_BEFORE_START);
        }
        return new Period(start, end);
    }

    // Several employments at the same time are allowed, but not with the same position in the same department.
    private void requireNoOverlaps(int personId, List<Assignment> assignments, Integer ownId) {
        boolean overlaps = employments.listByPerson(personId).stream()
                .filter(e -> !e.getId().equals(ownId))
                .flatMap(e -> e.getPositions().stream())
                .anyMatch(p -> assignments.stream()
                        .anyMatch(a -> a.isSameJob(p) && a.period().overlaps(p.getPeriod())));
        if (overlaps) throw new AppException(HttpStatus.CONFLICT, ErrorCode.EMPLOYMENT_OVERLAPS);
    }

    // Only ids: who works where is personal data and stays out of the log.
    private static void logChange(String message, int employmentId, int changedBy) {
        log.atInfo().addKeyValue("employmentId", employmentId).addKeyValue("changedBy", changedBy).log(message);
    }

    public Employment require(int id) {
        return employments.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, ErrorCode.EMPLOYMENT_NOT_FOUND));
    }
}
