package com.cs7.hcm.employment.position;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.employment.position.PositionImportResponses.Row;
import com.cs7.hcm.employment.position.PositionImportResponses.Status;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.ActiveStatus;
import jakarta.validation.Validation;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PositionImportServiceTest {

    private static final int ACTOR = 7;
    private static final PositionResponses.Summary HEALTH =
            new PositionResponses.Summary(4, "Лікар з охорони здоров'я", ActiveStatus.ACTIVE);

    @Mock PositionService positions;
    private PositionImportService service;

    @BeforeEach
    void setUp() {
        service = new PositionImportService(positions, Validation.buildDefaultValidatorFactory().getValidator());
        given(positions.list()).willReturn(List.of(HEALTH));
    }

    private List<Row> preview(String text) {
        return service.preview(text.getBytes(StandardCharsets.UTF_8)).rows();
    }

    @Test
    void previewTellsNewRowsFromExistingAndRepeatedOnes() {
        assertThat(preview("Назва\n Юрист \nЛІКАР  з охорони здоров’я\n\nюрист\n")).containsExactly(
                new Row(2, Status.NEW, "Юрист", null, null, null),
                new Row(3, Status.EXISTING, "ЛІКАР  з охорони здоров’я", null, HEALTH, null),
                new Row(5, Status.DUPLICATE, "юрист", null, null, 2));
        verify(positions, never()).create(any(), anyInt());
    }

    @Test
    void tooLongNamesAreInvalid() {
        String name = "a".repeat(256);
        assertThat(preview("name\n" + name)).containsExactly(
                new Row(2, Status.INVALID, name, "Назва має містити від 1 до 255 символів", null, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Назва", "ПОСАДА", "Назва посади", "name", "title", "job_title", "position"})
    void findsTheColumnByItsHeader(String header) {
        assertThat(preview("Код;" + header + "\n1;Юрист")).extracting(Row::name).containsExactly("Юрист");
    }

    @Test
    void rejectsAFileWithoutTheColumn() {
        assertThatThrownBy(() -> preview("Юрист\nБухгалтер"))
                .hasMessage(ErrorCode.IMPORT_POSITION_COLUMN_MISSING.message());
    }

    @Test
    void confirmCreatesEveryRow() {
        var lawyer = new PositionRequests.Save("Юрист");
        var driver = new PositionRequests.Save("Водій");

        assertThat(service.confirm(new PositionImportRequests.Confirm(List.of(lawyer, driver)), ACTOR))
                .isEqualTo(new PositionImportResponses.Result(2));
        verify(positions).create(lawyer, ACTOR);
        verify(positions).create(driver, ACTOR);
    }
}
