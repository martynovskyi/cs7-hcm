package com.cs7.hcm.identity.role;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.identity.permission.PermissionRepository;
import com.cs7.hcm.identity.permission.PermissionService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RoleServiceTest {

    @Mock RoleRepository roles;
    @Mock PermissionRepository permissions;
    @Mock PermissionService permissionService;
    @InjectMocks RoleService service;

    private final Role admin = new Role("Admin", 1);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(admin, "id", 1);
        given(roles.findById(1)).willReturn(Optional.of(admin));
        given(roles.findByName("Admin")).willReturn(Optional.of(admin));
        given(roles.save(any())).willAnswer(call -> call.getArgument(0));
    }

    @Test
    void namesAreUniqueButARoleMayKeepItsOwn() {
        assertThatThrownBy(() -> service.create("Admin", 1)).hasMessage(ErrorCode.ROLE_NAME_EXISTS.message());
        assertThatThrownBy(() -> service.update(2, "Admin")).hasMessage(ErrorCode.ROLE_NAME_EXISTS.message());
        assertThat(service.update(1, "Admin").getName()).isEqualTo("Admin");
        assertThat(service.update(1, "Boss").getName()).isEqualTo("Boss");
        assertThat(service.create("Editor", 7).getCreatedBy()).isEqualTo(7);
    }

    @Test
    void unknownRolesAreRejected() {
        assertThatThrownBy(() -> service.findById(9)).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.delete(9)).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.addPermission(9, 1, 1)).isInstanceOf(AppException.class);
        assertThatThrownBy(() -> service.assignToAccount(1, 9, 1)).isInstanceOf(AppException.class);
        verify(roles, never()).addPermission(anyInt(), anyInt(), anyInt());
        verify(roles, never()).assignToAccount(anyInt(), anyInt(), anyInt());
    }

    @Test
    void managesPermissionsAndAccounts() {
        service.addPermission(1, 2, 3);
        service.removePermission(1, 2);
        service.assignToAccount(5, 1, 3);
        service.delete(1);

        verify(permissionService).findById(2);
        verify(roles).addPermission(1, 2, 3);
        verify(roles).removePermission(1, 2);
        verify(roles).assignToAccount(5, 1, 3);
        verify(roles).delete(admin);
    }
}
