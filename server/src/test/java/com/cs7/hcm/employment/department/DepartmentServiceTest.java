package com.cs7.hcm.employment.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.ActiveStatus;
import java.util.List;
import java.util.Optional;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DepartmentServiceTest {

    private static final int ACTOR = 7;

    @Mock DepartmentRepository departments;
    @InjectMocks DepartmentService service;

    private final Department department = new Department("Бухгалтерія", "БУХ", 1);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(department, "id", 3);
        given(departments.findById(3)).willReturn(Optional.of(department));
        given(departments.findByNameIgnoreCase("бухгалтерія")).willReturn(Optional.of(department));
        given(departments.save(any())).willAnswer(call -> {
            ReflectionTestUtils.setField(call.<Department>getArgument(0), "id", 4);
            return call.getArgument(0);
        });
    }

    private static void assertFails(ThrowingCallable call, HttpStatus status, ErrorCode code) {
        assertThatThrownBy(call).isInstanceOfSatisfying(AppException.class, e -> {
            assertThat(e.status()).isEqualTo(status);
            assertThat(e.code()).isEqualTo(code);
        });
    }

    @Test
    void listsAndCreates() {
        given(departments.findAllByOrderByName()).willReturn(List.of(department));
        assertThat(service.list()).containsExactly(new DepartmentResponses.Summary(3, "Бухгалтерія", "БУХ", ActiveStatus.ACTIVE));
        assertThat(service.create(new DepartmentRequests.Save("Канцелярія", "КАНЦ"), ACTOR))
                .isEqualTo(new DepartmentResponses.Summary(4, "Канцелярія", "КАНЦ", ActiveStatus.ACTIVE));
    }

    @Test
    void namesAreUniqueIgnoringCaseButATitleMayKeepItsOwn() {
        var input = new DepartmentRequests.Save("бухгалтерія", null);
        assertFails(() -> service.create(input, ACTOR), HttpStatus.CONFLICT, ErrorCode.DEPARTMENT_NAME_EXISTS);
        verify(departments, never()).save(any());

        assertThat(service.update(3, input, ACTOR))
                .isEqualTo(new DepartmentResponses.Summary(3, "бухгалтерія", null, ActiveStatus.ACTIVE));
        assertThat(department.getUpdatedBy()).isEqualTo(ACTOR);
    }

    @Test
    void canBeMadeInactiveAndActiveAgain() {
        assertThat(service.updateStatus(3, ActiveStatus.INACTIVE, ACTOR))
                .isEqualTo(new DepartmentResponses.Summary(3, "Бухгалтерія", "БУХ", ActiveStatus.INACTIVE));
        assertThat(department.getUpdatedBy()).isEqualTo(ACTOR);
        // Editing the names does not bring it back.
        assertThat(service.update(3, new DepartmentRequests.Save("Бухгалтерія", null), ACTOR).status())
                .isEqualTo(ActiveStatus.INACTIVE);
        assertThat(service.updateStatus(3, ActiveStatus.ACTIVE, ACTOR).status()).isEqualTo(ActiveStatus.ACTIVE);
        assertFails(() -> service.updateStatus(9, ActiveStatus.ACTIVE, ACTOR),
                HttpStatus.NOT_FOUND, ErrorCode.DEPARTMENT_NOT_FOUND);
    }

    @Test
    void aTitleInUseCannotBeDeleted() {
        service.delete(3, ACTOR);
        verify(departments).delete(department);

        willThrow(new DataIntegrityViolationException("fk")).given(departments).flush();
        assertFails(() -> service.delete(3, ACTOR), HttpStatus.CONFLICT, ErrorCode.DEPARTMENT_IN_USE);
    }

    @Test
    void unknownTitlesAre404() {
        assertFails(() -> service.update(9, new DepartmentRequests.Save("x", null), ACTOR),
                HttpStatus.NOT_FOUND, ErrorCode.DEPARTMENT_NOT_FOUND);
        assertFails(() -> service.delete(9, ACTOR), HttpStatus.NOT_FOUND, ErrorCode.DEPARTMENT_NOT_FOUND);
    }
}
