package com.cs7.hcm.employment.department;

import com.cs7.hcm.shared.ActiveStatus;
import com.cs7.hcm.shared.CurrentUserId;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Permissions for these routes are declared in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/departments")
class DepartmentController {

    private final DepartmentService departmentService;

    DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    List<DepartmentResponses.Summary> list() {
        return departmentService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    DepartmentResponses.Summary create(@Valid @RequestBody DepartmentRequests.Save body, @CurrentUserId int userId) {
        return departmentService.create(body, userId);
    }

    @PatchMapping("/{id}")
    DepartmentResponses.Summary update(
            @PathVariable int id, @Valid @RequestBody DepartmentRequests.Save body, @CurrentUserId int userId) {
        return departmentService.update(id, body, userId);
    }

    @PatchMapping("/{id}/status")
    DepartmentResponses.Summary updateStatus(
            @PathVariable int id,
            @Valid @RequestBody DepartmentRequests.UpdateStatus body,
            @CurrentUserId int userId) {
        return departmentService.updateStatus(id, ActiveStatus.of(body.status()), userId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable int id, @CurrentUserId int userId) {
        departmentService.delete(id, userId);
    }
}
