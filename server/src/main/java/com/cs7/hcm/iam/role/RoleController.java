package com.cs7.hcm.iam.role;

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
@RequestMapping("/api/v1/roles")
class RoleController {

    private final RoleService roleService;

    RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    List<Role> list() {
        return roleService.list();
    }

    @GetMapping("/{id}")
    RoleResponses.Detail getById(@PathVariable int id) {
        return roleService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    RoleResponses.Detail create(@Valid @RequestBody RoleRequests.Save body, @CurrentUserId int userId) {
        return roleService.create(body, userId);
    }

    @PatchMapping("/{id}")
    RoleResponses.Detail update(
            @PathVariable int id, @Valid @RequestBody RoleRequests.Save body, @CurrentUserId int userId) {
        return roleService.update(id, body, userId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable int id, @CurrentUserId int userId) {
        roleService.delete(id, userId);
    }
}
