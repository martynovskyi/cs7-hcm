package com.cs7.hcm.iam.permission;

import com.cs7.hcm.shared.Scope;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PermissionRepository extends JpaRepository<Permission, Integer> {

    interface GrantRow {
        String getPermission();

        String getScope();
    }

    List<Permission> findAllByOrderByName();

    Optional<Permission> findByName(String name);

    @Query(nativeQuery = true, value = """
            SELECT p.name AS permission, rp.scope AS scope FROM iam.permission p
            JOIN iam.role_permission rp ON rp.permission_id = p.id
            WHERE rp.role_id = :roleId
            ORDER BY p.name
            """)
    List<GrantRow> grantRowsByRole(int roleId);

    @Query(nativeQuery = true, value = """
            SELECT p.name AS permission, rp.scope AS scope FROM iam.permission p
            JOIN iam.role_permission rp ON rp.permission_id = p.id
            JOIN iam.account_role ar ON ar.role_id = rp.role_id
            WHERE ar.account_id = :accountId
            ORDER BY p.name
            """)
    List<GrantRow> grantRowsByAccount(int accountId);

    default List<Grant> grantsByRole(int roleId) {
        return toGrants(grantRowsByRole(roleId));
    }

    /** What the account's roles give it together; the widest scope wins. */
    default List<Grant> grantsByAccount(int accountId) {
        return Grant.widest(toGrants(grantRowsByAccount(accountId)));
    }

    default List<String> authoritiesByAccount(int accountId) {
        return grantsByAccount(accountId).stream().map(Grant::authority).toList();
    }

    private static List<Grant> toGrants(List<GrantRow> rows) {
        return rows.stream().map(r -> new Grant(r.getPermission(), Scope.of(r.getScope()))).toList();
    }
}
