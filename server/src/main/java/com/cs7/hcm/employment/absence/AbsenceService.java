package com.cs7.hcm.employment.absence;

import com.cs7.hcm.employment.employment.Employment;
import com.cs7.hcm.employment.employment.EmploymentService;
import com.cs7.hcm.employment.employment.Period;
import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Days off and unused vacation of an employment. Both are only stored: an absence does not change a balance, and
 * nothing is worked out from the time worked yet.
 */
@Service
@Transactional
public class AbsenceService {

    private static final Logger log = LoggerFactory.getLogger(AbsenceService.class);
    // Catches mistyped years.
    private static final LocalDate EARLIEST_DATE = LocalDate.of(1900, 1, 1);

    private final AbsenceRepository absences;
    private final VacationBalanceRepository balances;
    private final EmploymentService employmentService;

    AbsenceService(AbsenceRepository absences, VacationBalanceRepository balances, EmploymentService employmentService) {
        this.absences = absences;
        this.balances = balances;
        this.employmentService = employmentService;
    }

    @Transactional(readOnly = true)
    AbsenceResponses.Overview overview(int employmentId) {
        employmentService.require(employmentId);
        return new AbsenceResponses.Overview(
                balances.findAllByEmploymentIdOrderByStartDateDesc(employmentId).stream()
                        .map(AbsenceResponses.Balance::of).toList(),
                absences.findAllByEmploymentIdOrderByStartDateDesc(employmentId).stream()
                        .map(AbsenceResponses.Summary::of).toList());
    }

    /** Balances with days left, of employments that are current on the given day, by the name of the person. */
    @Transactional(readOnly = true)
    public List<VacationBalance> listUnusedOfCurrent(LocalDate today) {
        return balances.listUnusedOfCurrent(today);
    }

    AbsenceResponses.Summary createAbsence(int employmentId, AbsenceRequests.SaveAbsence input, int createdBy) {
        Absence absence = new Absence(employmentService.require(employmentId), createdBy);
        change(absence, input, createdBy);
        absences.save(absence);
        logChange("Absence created", "absenceId", absence.getId(), createdBy);
        return AbsenceResponses.Summary.of(absence);
    }

    AbsenceResponses.Summary updateAbsence(int id, AbsenceRequests.SaveAbsence input, int updatedBy) {
        Absence absence = requireAbsence(id);
        change(absence, input, updatedBy);
        logChange("Absence updated", "absenceId", id, updatedBy);
        return AbsenceResponses.Summary.of(absence);
    }

    void deleteAbsence(int id, int deletedBy) {
        absences.delete(requireAbsence(id));
        logChange("Absence deleted", "absenceId", id, deletedBy);
    }

    AbsenceResponses.Balance createBalance(int employmentId, AbsenceRequests.SaveBalance input, int createdBy) {
        VacationBalance balance = new VacationBalance(employmentService.require(employmentId), createdBy);
        change(balance, input, createdBy);
        balances.save(balance);
        logChange("Vacation balance created", "vacationBalanceId", balance.getId(), createdBy);
        return AbsenceResponses.Balance.of(balance);
    }

    AbsenceResponses.Balance updateBalance(int id, AbsenceRequests.SaveBalance input, int updatedBy) {
        VacationBalance balance = requireBalance(id);
        change(balance, input, updatedBy);
        logChange("Vacation balance updated", "vacationBalanceId", id, updatedBy);
        return AbsenceResponses.Balance.of(balance);
    }

    void deleteBalance(int id, int deletedBy) {
        balances.delete(requireBalance(id));
        logChange("Vacation balance deleted", "vacationBalanceId", id, deletedBy);
    }

    private void change(Absence absence, AbsenceRequests.SaveAbsence input, int changedBy) {
        LocalDate start = input.startDate();
        LocalDate end = input.endDate();
        requireValidPeriod(start, end);
        if (input.days() > ChronoUnit.DAYS.between(start, end) + 1) {
            throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.ABSENCE_TOO_MANY_DAYS);
        }
        Employment employment = absence.getEmployment();
        Period worked = employment.getPeriod();
        if (worked.start() != null && start.isBefore(worked.start())
                || worked.end() != null && end.isAfter(worked.end())) {
            throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.ABSENCE_OUTSIDE_EMPLOYMENT);
        }
        boolean overlaps = absences.findAllByEmploymentIdOrderByStartDateDesc(employment.getId()).stream()
                .anyMatch(other -> !other.getId().equals(absence.getId()) && other.overlaps(start, end));
        if (overlaps) throw new AppException(HttpStatus.CONFLICT, ErrorCode.ABSENCE_OVERLAPS);
        absence.change(AbsenceType.of(input.type()), start, end, input.days(), changedBy);
    }

    // The period may go beyond the employment, e.g. a calendar year in which the person was hired.
    private void change(VacationBalance balance, AbsenceRequests.SaveBalance input, int changedBy) {
        LocalDate start = input.startDate();
        LocalDate end = input.endDate();
        requireValidPeriod(start, end);
        boolean overlaps = balances.findAllByEmploymentIdOrderByStartDateDesc(balance.getEmployment().getId()).stream()
                .anyMatch(other -> !other.getId().equals(balance.getId()) && other.overlaps(start, end));
        if (overlaps) throw new AppException(HttpStatus.CONFLICT, ErrorCode.VACATION_BALANCE_OVERLAPS);
        balance.change(start, end, input.days(), changedBy);
    }

    private static void requireValidPeriod(LocalDate start, LocalDate end) {
        if (start.isBefore(EARLIEST_DATE)) throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.PERIOD_TOO_EARLY);
        if (end.isBefore(start)) throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.PERIOD_END_BEFORE_START);
    }

    private Absence requireAbsence(int id) {
        return absences.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, ErrorCode.ABSENCE_NOT_FOUND));
    }

    private VacationBalance requireBalance(int id) {
        return balances.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, ErrorCode.VACATION_BALANCE_NOT_FOUND));
    }

    // Only ids: who is away and why is personal data and stays out of the log.
    private static void logChange(String message, String idKey, int id, int changedBy) {
        log.atInfo().addKeyValue(idKey, id).addKeyValue("changedBy", changedBy).log(message);
    }
}
