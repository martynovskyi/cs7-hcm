package com.cs7.hcm.employment.position;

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
class PositionServiceTest {

    private static final int ACTOR = 7;

    @Mock PositionRepository positions;
    @InjectMocks PositionService service;

    private final Position position = new Position("Бухгалтер", 1);

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(position, "id", 3);
        given(positions.findById(3)).willReturn(Optional.of(position));
        given(positions.findByNameIgnoreCase("бухгалтер")).willReturn(Optional.of(position));
        given(positions.save(any())).willAnswer(call -> {
            ReflectionTestUtils.setField(call.<Position>getArgument(0), "id", 4);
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
        given(positions.findAllByOrderByName()).willReturn(List.of(position));
        assertThat(service.list()).containsExactly(new PositionResponses.Summary(3, "Бухгалтер", ActiveStatus.ACTIVE));
        assertThat(service.create(new PositionRequests.Save("Юрист"), ACTOR))
                .isEqualTo(new PositionResponses.Summary(4, "Юрист", ActiveStatus.ACTIVE));
    }

    @Test
    void namesAreUniqueIgnoringCaseButATitleMayKeepItsOwn() {
        var input = new PositionRequests.Save("бухгалтер");
        assertFails(() -> service.create(input, ACTOR), HttpStatus.CONFLICT, ErrorCode.POSITION_NAME_EXISTS);
        verify(positions, never()).save(any());

        assertThat(service.update(3, input, ACTOR).name()).isEqualTo("бухгалтер");
        assertThat(position.getUpdatedBy()).isEqualTo(ACTOR);
    }

    @Test
    void canBeMadeInactiveAndActiveAgain() {
        assertThat(service.updateStatus(3, ActiveStatus.INACTIVE, ACTOR))
                .isEqualTo(new PositionResponses.Summary(3, "Бухгалтер", ActiveStatus.INACTIVE));
        assertThat(position.getUpdatedBy()).isEqualTo(ACTOR);
        // Renaming does not bring it back.
        assertThat(service.update(3, new PositionRequests.Save("Бухгалтер"), ACTOR).status())
                .isEqualTo(ActiveStatus.INACTIVE);
        assertThat(service.updateStatus(3, ActiveStatus.ACTIVE, ACTOR).status()).isEqualTo(ActiveStatus.ACTIVE);
        assertFails(() -> service.updateStatus(9, ActiveStatus.ACTIVE, ACTOR),
                HttpStatus.NOT_FOUND, ErrorCode.POSITION_NOT_FOUND);
    }

    @Test
    void aTitleInUseCannotBeDeleted() {
        service.delete(3, ACTOR);
        verify(positions).delete(position);

        willThrow(new DataIntegrityViolationException("fk")).given(positions).flush();
        assertFails(() -> service.delete(3, ACTOR), HttpStatus.CONFLICT, ErrorCode.POSITION_IN_USE);
    }

    @Test
    void unknownTitlesAre404() {
        assertFails(() -> service.update(9, new PositionRequests.Save("x"), ACTOR),
                HttpStatus.NOT_FOUND, ErrorCode.POSITION_NOT_FOUND);
        assertFails(() -> service.delete(9, ACTOR), HttpStatus.NOT_FOUND, ErrorCode.POSITION_NOT_FOUND);
    }
}
