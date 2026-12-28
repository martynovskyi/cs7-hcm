package com.cs7.hcm.employment.employment;

import com.cs7.hcm.shared.CurrentUserId;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Permissions for these routes are declared in SecurityConfig. */
@RestController
@RequestMapping("/api/v1")
class AbsenceController {

    private final AbsenceService absenceService;

    AbsenceController(AbsenceService absenceService) {
        this.absenceService = absenceService;
    }

    @GetMapping("/employments/{employmentId}/absences")
    AbsenceResponses.Overview overview(@PathVariable int employmentId) {
        return absenceService.overview(employmentId);
    }

    @PostMapping("/employments/{employmentId}/absences")
    @ResponseStatus(HttpStatus.CREATED)
    AbsenceResponses.Summary createAbsence(
            @PathVariable int employmentId,
            @Valid @RequestBody AbsenceRequests.SaveAbsence body,
            @CurrentUserId int userId) {
        return absenceService.createAbsence(employmentId, body, userId);
    }

    @PatchMapping("/absences/{id}")
    AbsenceResponses.Summary updateAbsence(
            @PathVariable int id, @Valid @RequestBody AbsenceRequests.SaveAbsence body, @CurrentUserId int userId) {
        return absenceService.updateAbsence(id, body, userId);
    }

    @DeleteMapping("/absences/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteAbsence(@PathVariable int id, @CurrentUserId int userId) {
        absenceService.deleteAbsence(id, userId);
    }

    @PostMapping("/employments/{employmentId}/vacation-balances")
    @ResponseStatus(HttpStatus.CREATED)
    AbsenceResponses.Balance createBalance(
            @PathVariable int employmentId,
            @Valid @RequestBody AbsenceRequests.SaveBalance body,
            @CurrentUserId int userId) {
        return absenceService.createBalance(employmentId, body, userId);
    }

    @PatchMapping("/vacation-balances/{id}")
    AbsenceResponses.Balance updateBalance(
            @PathVariable int id, @Valid @RequestBody AbsenceRequests.SaveBalance body, @CurrentUserId int userId) {
        return absenceService.updateBalance(id, body, userId);
    }

    @DeleteMapping("/vacation-balances/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteBalance(@PathVariable int id, @CurrentUserId int userId) {
        absenceService.deleteBalance(id, userId);
    }
}
