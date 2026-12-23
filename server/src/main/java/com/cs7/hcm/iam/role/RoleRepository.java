package com.cs7.hcm.iam.role;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

// The link tables carry created_by, so they are written with native queries instead of @ManyToMany.
public interface RoleRepository extends JpaRepository<Role, Integer> {

    List<Role> findAllByOrderByName();

    Optional<Role> findByName(String name);

    @Query(nativeQuery = true, value = """
            SELECT r.* FROM iam.role r
            JOIN iam.account_role ar ON ar.role_id = r.id
            WHERE ar.account_id = :accountId
            ORDER BY r.name
            """)
    List<Role> listByAccount(int accountId);

    @Query(nativeQuery = true, value = """
            SELECT EXISTS (SELECT 1 FROM iam.account_role WHERE role_id = :roleId)
            """)
    boolean isAssigned(int roleId);

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO iam.account_role (account_id, role_id, created_at, created_by)
            VALUES (:accountId, :roleId, NOW() AT TIME ZONE 'UTC', :createdBy) ON CONFLICT DO NOTHING
            """)
    void assignToAccount(int accountId, int roleId, int createdBy);

    @Modifying
    @Query(nativeQuery = true, value = """
            DELETE FROM iam.account_role WHERE account_id = :accountId AND role_id = :roleId
            """)
    void unassignFromAccount(int accountId, int roleId);

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO iam.role_permission (role_id, permission_id, scope, created_at, created_by)
            VALUES (:roleId, :permissionId, :scope, NOW() AT TIME ZONE 'UTC', :createdBy)
            ON CONFLICT (role_id, permission_id) DO UPDATE
            SET scope = EXCLUDED.scope, created_at = EXCLUDED.created_at, created_by = EXCLUDED.created_by
            """)
    void setPermission(int roleId, int permissionId, String scope, int createdBy);

    @Modifying
    @Query(nativeQuery = true, value = """
            DELETE FROM iam.role_permission WHERE role_id = :roleId AND permission_id = :permissionId
            """)
    void removePermission(int roleId, int permissionId);
}
