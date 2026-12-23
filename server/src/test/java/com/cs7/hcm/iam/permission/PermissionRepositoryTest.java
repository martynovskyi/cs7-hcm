package com.cs7.hcm.iam.permission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import com.cs7.hcm.shared.Scope;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Covers the default methods; the queries need a real database. */
class PermissionRepositoryTest {

    private final PermissionRepository permissions = mock(CALLS_REAL_METHODS);

    private static PermissionRepository.GrantRow row(String permission, String scope) {
        PermissionRepository.GrantRow row = mock();
        given(row.getPermission()).willReturn(permission);
        given(row.getScope()).willReturn(scope);
        return row;
    }

    @Test
    void mergesTheGrantsOfAllRolesOfAnAccount() {
        var rows = List.of(row("a:read", "own"), row("a:read", "all"), row("b:read", "own"));
        doReturn(rows).when(permissions).grantRowsByAccount(1);

        assertThat(permissions.grantsByAccount(1))
                .containsExactly(new Grant("a:read", Scope.ALL), new Grant("b:read", Scope.OWN));
        assertThat(permissions.authoritiesByAccount(1)).containsExactly("a:read", "b:read:own");
    }
}
