package com.cs7.hcm.iam.role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.iam.permission.Grant;
import com.cs7.hcm.iam.permission.GrantGuard;
import com.cs7.hcm.iam.permission.Permission;
import com.cs7.hcm.iam.permission.PermissionRepository;
import com.cs7.hcm.shared.Scope;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RoleServiceTest {

    private static final int ACTOR = 7;
    private static final Grant READ = new Grant("account:read", Scope.ALL);
    private static final Grant WRITE = new Grant("account:update", Scope.ALL);

    @Mock RoleRepository roles;
    @Mock PermissionRepository permissions;
    @Mock GrantGuard guard;
    @InjectMocks RoleService service;

    private final Role editor = new Role("Editor", 1);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(editor, "id", 5);
        given(roles.findById(5)).willReturn(Optional.of(editor));
        given(roles.findByName("Editor")).willReturn(Optional.of(editor));
        given(roles.save(any())).willAnswer(call -> {
            ReflectionTestUtils.setField(call.<Role>getArgument(0), "id", 6);
            return call.getArgument(0);
        });
        given(permissions.grantsByRole(5)).willReturn(List.of(READ));
        List<Permission> known = List.of(permission(1, "account:read"), permission(2, "account:update"));
        given(permissions.findAllByOrderByName()).willReturn(known);
    }

    private static Permission permission(int id, String name) {
        Permission permission = new Permission(name, 1);
        ReflectionTestUtils.setField(permission, "id", id);
        return permission;
    }

    private static RoleRequests.Save input(String name, String... permissions) {
        return new RoleRequests.Save(
                name, Stream.of(permissions).map(p -> new RoleRequests.RolePermission(p, "all")).toList());
    }

    private static void assertFails(HttpStatus status, ErrorCode code, ThrowingCallable call) {
        assertThatThrownBy(call).isInstanceOfSatisfying(AppException.class, e -> {
            assertThat(e.status()).isEqualTo(status);
            assertThat(e.code()).isEqualTo(code);
        });
    }

    private void assertNothingWritten() {
        verify(roles, never()).save(any());
        verify(roles, never()).delete(any());
        verify(roles, never()).setPermission(anyInt(), anyInt(), any(), anyInt());
        verify(roles, never()).removePermission(anyInt(), anyInt());
        assertThat(editor.getName()).isEqualTo("Editor");
    }

    @Test
    void createStoresTheRoleWithItsGrants() {
        var created = service.create(input("Viewer", "account:read"), ACTOR);

        assertThat(created.id()).isEqualTo(6);
        assertThat(created.createdBy()).isEqualTo(ACTOR);
        assertThat(created.permissions()).containsExactly(new RoleResponses.RolePermission("account:read", Scope.ALL));
        verify(roles).setPermission(6, 1, "all", ACTOR);
    }

    @Test
    void updateRenamesAndWritesOnlyTheDifferences() {
        given(permissions.grantsByRole(5)).willReturn(List.of(READ, new Grant("account:update", Scope.OWN)));
        service.update(5, input("Boss", "account:read", "account:update"), ACTOR);

        assertThat(editor.getName()).isEqualTo("Boss");
        verify(roles).setPermission(5, 2, "all", ACTOR);
        verify(roles, never()).setPermission(5, 1, "all", ACTOR);
        verify(roles, never()).removePermission(anyInt(), anyInt());

        given(permissions.grantsByRole(5)).willReturn(List.of(READ, WRITE));
        service.update(5, input("Boss", "account:read"), ACTOR);
        verify(roles).removePermission(5, 2);
    }

    @Test
    void namesAreUniqueButARoleMayKeepItsOwn() {
        assertFails(HttpStatus.CONFLICT, ErrorCode.ROLE_NAME_EXISTS, () -> service.create(input("Editor"), ACTOR));
        assertNothingWritten();
        assertThat(service.update(5, input("Editor", "account:read"), ACTOR).name()).isEqualTo("Editor");
    }

    @Test
    void unknownRolesAreRejected() {
        assertFails(HttpStatus.NOT_FOUND, ErrorCode.ROLE_NOT_FOUND, () -> service.findById(9));
        assertFails(HttpStatus.NOT_FOUND, ErrorCode.ROLE_NOT_FOUND, () -> service.update(9, input("x"), ACTOR));
        assertFails(HttpStatus.NOT_FOUND, ErrorCode.ROLE_NOT_FOUND, () -> service.delete(9, ACTOR));
    }

    @Test
    void rejectsRepeatedPermissionsAndUnsupportedScopes() {
        assertFails(HttpStatus.BAD_REQUEST, ErrorCode.INVALID_REQUEST,
                () -> service.create(input("x", "account:read", "account:read"), ACTOR));
        var own = new RoleRequests.Save("x", List.of(new RoleRequests.RolePermission("account:read", "own")));
        assertFails(HttpStatus.BAD_REQUEST, ErrorCode.SCOPE_NOT_ALLOWED, () -> service.create(own, ACTOR));
        assertNothingWritten();
    }

    @Test
    void nobodyCanGrantWhatTheyLack() {
        willThrow(new AppException(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS))
                .given(guard).requireCovers(ACTOR, List.of(WRITE));

        assertFails(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS,
                () -> service.create(input("x", "account:update"), ACTOR));
        assertFails(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS,
                () -> service.update(5, input("x", "account:update"), ACTOR));
        assertNothingWritten();
    }

    @Test
    void nobodyCanChangeARoleStrongerThanTheirs() {
        willThrow(new AppException(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS))
                .given(guard).requireCoversRole(ACTOR, 5);

        assertFails(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS, () -> service.update(5, input("x"), ACTOR));
        assertFails(HttpStatus.FORBIDDEN, ErrorCode.INSUFFICIENT_GRANTS, () -> service.delete(5, ACTOR));
        assertNothingWritten();
    }

    @Test
    void nobodyCanChangeTheirOwnRole() {
        given(roles.listByAccount(ACTOR)).willReturn(List.of(editor));

        assertFails(HttpStatus.BAD_REQUEST, ErrorCode.CANNOT_CHANGE_OWN_ROLE,
                () -> service.update(5, input("x"), ACTOR));
        assertFails(HttpStatus.BAD_REQUEST, ErrorCode.CANNOT_CHANGE_OWN_ROLE, () -> service.delete(5, ACTOR));
        assertNothingWritten();
    }

    @Test
    void deletesOnlyUnassignedRoles() {
        given(roles.isAssigned(5)).willReturn(true);
        assertFails(HttpStatus.CONFLICT, ErrorCode.ROLE_IN_USE, () -> service.delete(5, ACTOR));
        assertNothingWritten();

        given(roles.isAssigned(5)).willReturn(false);
        service.delete(5, ACTOR);
        verify(roles).delete(editor);
    }
}
