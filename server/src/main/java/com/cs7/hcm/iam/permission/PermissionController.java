package com.cs7.hcm.iam.permission;

import com.cs7.hcm.config.Permissions;
import com.cs7.hcm.shared.Scope;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Permissions for these routes are declared in SecurityConfig. */
@RestController
@RequestMapping("/api/v1/permissions")
class PermissionController {

    /** @param scopes the scopes a role may hold this permission with */
    record Item(String name, List<Scope> scopes) {}

    private final PermissionService permissionService;

    PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping
    List<Item> list() {
        return permissionService.list().stream()
                .map(p -> new Item(p.getName(), Permissions.allowedScopes(p.getName())))
                .toList();
    }
}
