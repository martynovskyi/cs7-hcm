package com.cs7.hcm.identity.permission;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.errors.ErrorCode;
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
class PermissionServiceTest {

    @Mock PermissionRepository permissions;
    @InjectMocks PermissionService service;

    private final Permission read = new Permission("read", 1);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(read, "id", 1);
        given(permissions.findById(1)).willReturn(Optional.of(read));
        given(permissions.findByName("read")).willReturn(Optional.of(read));
        given(permissions.save(any())).willAnswer(call -> call.getArgument(0));
    }

    @Test
    void namesAreUniqueButAPermissionMayKeepItsOwn() {
        assertThatThrownBy(() -> service.create("read", 1)).hasMessage(ErrorCode.PERMISSION_NAME_EXISTS.message());
        assertThatThrownBy(() -> service.update(2, "read")).hasMessage(ErrorCode.PERMISSION_NAME_EXISTS.message());
        assertThat(service.update(1, "read").getName()).isEqualTo("read");
        assertThat(service.create("write", 7).getCreatedBy()).isEqualTo(7);
    }

    @Test
    void deleteAndFindRejectUnknownIds() {
        assertThatThrownBy(() -> service.findById(9)).hasMessage(ErrorCode.PERMISSION_NOT_FOUND.message());
        assertThatThrownBy(() -> service.delete(9)).hasMessage(ErrorCode.PERMISSION_NOT_FOUND.message());
        service.delete(1);
        verify(permissions).delete(read);
    }
}
