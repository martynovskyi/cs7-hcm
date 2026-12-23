package com.cs7.hcm.iam.permission;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.Scope;
import java.util.List;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GrantGuardTest {

    private static final Grant READ_OWN = new Grant("person:read", Scope.OWN);
    private static final Grant READ_ALL = new Grant("person:read", Scope.ALL);
    private static final Grant WRITE = new Grant("person:write", Scope.ALL);

    private final PermissionRepository permissions = mock();
    private final GrantGuard guard = new GrantGuard(permissions);

    @BeforeEach
    void setUp() {
        given(permissions.grantsByAccount(1)).willReturn(List.of(READ_ALL));
        given(permissions.grantsByAccount(2)).willReturn(List.of(READ_OWN));
    }

    private static void assertRejected(ThrowingCallable call) {
        assertThatThrownBy(call)
                .isInstanceOf(AppException.class)
                .hasMessage(ErrorCode.INSUFFICIENT_GRANTS.message());
    }

    @Test
    void allowsGrantsTheActorHasAtLeastAsWide() {
        assertThatCode(() -> guard.requireCovers(1, List.of(READ_ALL, READ_OWN))).doesNotThrowAnyException();
        assertThatCode(() -> guard.requireCovers(3, List.of())).doesNotThrowAnyException();
    }

    @Test
    void rejectsMissingOrWiderGrants() {
        assertRejected(() -> guard.requireCovers(1, List.of(READ_ALL, WRITE)));
        assertRejected(() -> guard.requireCovers(2, List.of(READ_ALL)));
        assertRejected(() -> guard.requireCovers(3, List.of(READ_OWN)));
    }

    @Test
    void comparesWithAccountsAndRoles() {
        given(permissions.grantsByRole(5)).willReturn(List.of(WRITE));

        assertThatCode(() -> guard.requireCoversAccount(1, 2)).doesNotThrowAnyException();
        assertRejected(() -> guard.requireCoversAccount(2, 1));
        assertRejected(() -> guard.requireCoversRole(1, 5));
    }
}
