package com.cs7.hcm.identity.role;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.identity.permission.Permission;
import com.cs7.hcm.identity.permission.PermissionRepository;
import com.cs7.hcm.identity.permission.PermissionService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class RoleService {

    public record RoleWithPermissions(Role role, List<Permission> permissions) {}

    private final RoleRepository roles;
    private final PermissionRepository permissions;
    private final PermissionService permissionService;

    RoleService(RoleRepository roles, PermissionRepository permissions, PermissionService permissionService) {
        this.roles = roles;
        this.permissions = permissions;
        this.permissionService = permissionService;
    }

    @Transactional(readOnly = true)
    public List<Role> list() {
        return roles.findAllByOrderByName();
    }

    @Transactional(readOnly = true)
    public RoleWithPermissions findById(int id) {
        return new RoleWithPermissions(require(id), permissions.listByRole(id));
    }

    public Role create(String name, int createdBy) {
        requireNameFree(name, null);
        return roles.save(new Role(name, createdBy));
    }

    public Role update(int id, String name) {
        requireNameFree(name, id);
        Role role = require(id);
        role.rename(name);
        return role;
    }

    public void delete(int id) {
        roles.delete(require(id));
    }

    public void addPermission(int roleId, int permissionId, int createdBy) {
        require(roleId);
        permissionService.findById(permissionId);
        roles.addPermission(roleId, permissionId, createdBy);
    }

    public void removePermission(int roleId, int permissionId) {
        require(roleId);
        roles.removePermission(roleId, permissionId);
    }

    @Transactional(readOnly = true)
    public List<Role> listByAccount(int accountId) {
        return roles.listByAccount(accountId);
    }

    public void assignToAccount(int accountId, int roleId, int createdBy) {
        require(roleId);
        roles.assignToAccount(accountId, roleId, createdBy);
    }

    public void unassignFromAccount(int accountId, int roleId) {
        roles.unassignFromAccount(accountId, roleId);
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
