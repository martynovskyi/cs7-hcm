package com.cs7.hcm.identity.role;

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
            SELECT r.* FROM identity.role r
            JOIN identity.account_role ar ON ar.role_id = r.id
            WHERE ar.account_id = :accountId
            ORDER BY r.name
            """)
    List<Role> listByAccount(int accountId);

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO identity.account_role (account_id, role_id, created_at, created_by)
            VALUES (:accountId, :roleId, NOW() AT TIME ZONE 'UTC', :createdBy) ON CONFLICT DO NOTHING
            """)
    void assignToAccount(int accountId, int roleId, int createdBy);

    @Modifying
    @Query(nativeQuery = true, value = """
            DELETE FROM identity.account_role WHERE account_id = :accountId AND role_id = :roleId
            """)
    void unassignFromAccount(int accountId, int roleId);

    @Modifying
    @Query(nativeQuery = true, value = """
            INSERT INTO identity.role_permission (role_id, permission_id, created_at, created_by)
            VALUES (:roleId, :permissionId, NOW() AT TIME ZONE 'UTC', :createdBy) ON CONFLICT DO NOTHING
            """)
    void addPermission(int roleId, int permissionId, int createdBy);

    @Modifying
    @Query(nativeQuery = true, value = """
            DELETE FROM identity.role_permission WHERE role_id = :roleId AND permission_id = :permissionId
            """)
    void removePermission(int roleId, int permissionId);
}
