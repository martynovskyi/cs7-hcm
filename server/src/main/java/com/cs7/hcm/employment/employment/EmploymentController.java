package com.cs7.hcm.employment.employment;

import com.cs7.hcm.shared.CurrentUserId;
import com.cs7.hcm.shared.PageQuery;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Permissions for these routes are declared in SecurityConfig. */
@RestController
@RequestMapping("/api/v1")
class EmploymentController {

    private final EmploymentService employmentService;

    EmploymentController(EmploymentService employmentService) {
        this.employmentService = employmentService;
    }

    @GetMapping("/employments")
    EmploymentResponses.PageOf list(
            @RequestParam(required = false) String page,
            @RequestParam(required = false) String limit,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String order) {
        return employmentService.list(EmploymentListQuery.of(PageQuery.of(page, limit, search), status, sort, order));
    }

    @GetMapping("/employments/{id}")
    EmploymentResponses.Summary get(@PathVariable int id) {
        return employmentService.get(id);
    }

    @GetMapping("/people/{personId}/employments")
    List<EmploymentResponses.Summary> listByPerson(@PathVariable int personId) {
        return employmentService.listByPerson(personId);
    }

    @PostMapping("/people/{personId}/employments")
    @ResponseStatus(HttpStatus.CREATED)
    EmploymentResponses.Summary create(
            @PathVariable int personId, @Valid @RequestBody EmploymentRequests.Save body, @CurrentUserId int userId) {
        return employmentService.create(personId, body, userId);
    }

    @PatchMapping("/employments/{id}")
    EmploymentResponses.Summary update(
            @PathVariable int id, @Valid @RequestBody EmploymentRequests.Save body, @CurrentUserId int userId) {
        return employmentService.update(id, body, userId);
    }

    @DeleteMapping("/employments/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable int id, @CurrentUserId int userId) {
        employmentService.delete(id, userId);
    }
}
