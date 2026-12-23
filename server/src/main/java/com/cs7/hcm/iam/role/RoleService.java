package com.cs7.hcm.iam.role;

import com.cs7.hcm.config.Permissions;
import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.iam.permission.Grant;
import com.cs7.hcm.iam.permission.GrantGuard;
import com.cs7.hcm.iam.permission.Permission;
import com.cs7.hcm.iam.permission.PermissionRepository;
import com.cs7.hcm.shared.Scope;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RoleService {

    private static final Logger log = LoggerFactory.getLogger(RoleService.class);

    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final GrantGuard guard;

    RoleService(RoleRepository roles, PermissionRepository permissions, GrantGuard guard) {
        this.roles = roles;
        this.permissions = permissions;
        this.guard = guard;
    }

    @Transactional(readOnly = true)
    public List<Role> list() {
        return roles.findAllByOrderByName();
    }

    @Transactional(readOnly = true)
    RoleResponses.Detail findById(int id) {
        return RoleResponses.Detail.of(require(id), permissions.grantsByRole(id));
    }

    RoleResponses.Detail create(RoleRequests.Save input, int createdBy) {
        requireNameFree(input.name(), null);
        List<Grant> wanted = toGrants(input);
        guard.requireCovers(createdBy, wanted);

        Role role = roles.save(new Role(input.name(), createdBy));
        replaceGrants(role.getId(), List.of(), wanted, createdBy);

        logChange("Role created", role.getId(), createdBy);
        return RoleResponses.Detail.of(role, wanted);
    }

    RoleResponses.Detail update(int id, RoleRequests.Save input, int updatedBy) {
        Role role = require(id);
        requireMayChange(id, updatedBy);
        requireNameFree(input.name(), id);
        List<Grant> wanted = toGrants(input);
        guard.requireCovers(updatedBy, wanted);

        role.rename(input.name());
        replaceGrants(id, permissions.grantsByRole(id), wanted, updatedBy);

        logChange("Role updated", id, updatedBy);
        return RoleResponses.Detail.of(role, wanted);
    }

    void delete(int id, int deletedBy) {
        Role role = require(id);
        requireMayChange(id, deletedBy);
        // The database would silently take the role away from its accounts.
        if (roles.isAssigned(id)) throw new AppException(HttpStatus.CONFLICT, ErrorCode.ROLE_IN_USE);

        roles.delete(role);
        logChange("Role deleted", id, deletedBy);
    }

    // Changing one's own role could leave nobody able to manage access.
    private void requireMayChange(int roleId, int actorId) {
        if (roles.listByAccount(actorId).stream().anyMatch(r -> r.getId() == roleId)) {
            throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.CANNOT_CHANGE_OWN_ROLE);
        }
        guard.requireCoversRole(actorId, roleId);
    }

    private static List<Grant> toGrants(RoleRequests.Save input) {
        List<Grant> grants =
                input.permissions().stream().map(p -> new Grant(p.name(), Scope.of(p.scope()))).toList();
        if (grants.stream().map(Grant::permission).distinct().count() != grants.size()) {
            throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_REQUEST);
        }
        if (!grants.stream().allMatch(g -> Permissions.allowedScopes(g.permission()).contains(g.scope()))) {
            throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.SCOPE_NOT_ALLOWED);
        }
        return grants;
    }

    // Writes only the differences, so that untouched rows keep their created_at and created_by.
    // Unknown permissions never get here: nobody holds them, so GrantGuard rejects them.
    private void replaceGrants(int roleId, List<Grant> current, List<Grant> wanted, int changedBy) {
        Map<String, Permission> byName = permissions.findAllByOrderByName().stream()
                .collect(Collectors.toMap(Permission::getName, Function.identity()));

        current.stream()
                .filter(c -> wanted.stream().noneMatch(w -> w.permission().equals(c.permission())))
                .forEach(c -> roles.removePermission(roleId, byName.get(c.permission()).getId()));
        wanted.stream()
                .filter(w -> !current.contains(w))
                .forEach(w -> roles.setPermission(
                        roleId, byName.get(w.permission()).getId(), w.scope().value(), changedBy));
    }

    private static void logChange(String message, int roleId, int changedBy) {
        log.atInfo().addKeyValue("roleId", roleId).addKeyValue("changedBy", changedBy).log(message);
    }

    private Role require(int id) {
        return roles.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, ErrorCode.ROLE_NOT_FOUND));
    }

    private void requireNameFree(String name, Integer ownId) {
        roles.findByName(name).filter(r -> !r.getId().equals(ownId)).ifPresent(r -> {
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.ROLE_NAME_EXISTS);
        });
    }
}
