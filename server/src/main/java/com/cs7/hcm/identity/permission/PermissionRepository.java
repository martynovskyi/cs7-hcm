package com.cs7.hcm.identity.permission;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PermissionRepository extends JpaRepository<Permission, Integer> {

    List<Permission> findAllByOrderByName();

    Optional<Permission> findByName(String name);

    @Query(nativeQuery = true, value = """
            SELECT p.* FROM identity.permission p
            JOIN identity.role_permission rp ON rp.permission_id = p.id
            WHERE rp.role_id = :roleId
            ORDER BY p.name
            """)
    List<Permission> listByRole(int roleId);

    @Query(nativeQuery = true, value = """
            SELECT DISTINCT p.name FROM identity.permission p
            JOIN identity.role_permission rp ON rp.permission_id = p.id
            JOIN identity.account_role ar ON ar.role_id = rp.role_id
            WHERE ar.account_id = :accountId
            ORDER BY p.name
            """)
    List<String> namesByAccount(int accountId);
}
