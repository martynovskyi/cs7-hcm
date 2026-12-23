package com.cs7.hcm.iam.permission;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import java.util.Collection;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/**
 * Keeps account and role managers from gaining more access than they have, whether by handing it
 * out or by taking over an account that has it (e.g. resetting its password).
 */
@Component
public class GrantGuard {

    private final PermissionRepository permissions;

    GrantGuard(PermissionRepository permissions) {
        this.permissions = permissions;
    }

    /** @throws AppException 403 unless the acting account has every one of these grants itself */
    public void requireCovers(int actorId, Collection<Grant> grants) {
        List<Grant> own = permissions.grantsByAccount(actorId);
        if (!grants.stream().allMatch(g -> own.stream().anyMatch(o -> o.covers(g)))) {
            throw new AppException(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS);
        }
    }

    public void requireCoversAccount(int actorId, int accountId) {
        requireCovers(actorId, permissions.grantsByAccount(accountId));
    }

    public void requireCoversRole(int actorId, int roleId) {
        requireCovers(actorId, permissions.grantsByRole(roleId));
    }
}
