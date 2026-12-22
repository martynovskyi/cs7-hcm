package com.cs7.hcm.identity.permission;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class PermissionService {

    private final PermissionRepository permissions;

    PermissionService(PermissionRepository permissions) {
        this.permissions = permissions;
    }

    @Transactional(readOnly = true)
    public List<Permission> list() {
        return permissions.findAllByOrderByName();
    }

    @Transactional(readOnly = true)
    public Permission findById(int id) {
        return permissions.findById(id)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, ErrorCode.PERMISSION_NOT_FOUND));
    }

    public Permission create(String name, int createdBy) {
        requireNameFree(name, null);
        return permissions.save(new Permission(name, createdBy));
    }

    public Permission update(int id, String name) {
        requireNameFree(name, id);
        Permission permission = findById(id);
        permission.rename(name);
        return permission;
    }

    public void delete(int id) {
        permissions.delete(findById(id));
    }

    private void requireNameFree(String name, Integer ownId) {
        permissions.findByName(name).filter(p -> !p.getId().equals(ownId)).ifPresent(p -> {
            throw new AppException(HttpStatus.CONFLICT, ErrorCode.PERMISSION_NAME_EXISTS);
        });
    }
}
