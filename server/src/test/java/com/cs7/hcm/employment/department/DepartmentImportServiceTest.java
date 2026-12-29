package com.cs7.hcm.employment.department;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.employment.department.DepartmentImportResponses.Row;
import com.cs7.hcm.employment.department.DepartmentImportResponses.Status;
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
class DepartmentImportServiceTest {

    private static final int ACTOR = 7;
    private static final DepartmentResponses.Summary HEALTH =
            new DepartmentResponses.Summary(4, "Відділ охорони здоров'я", "ВОЗ", ActiveStatus.ACTIVE);

    @Mock DepartmentService departments;
    private DepartmentImportService service;

    @BeforeEach
    void setUp() {
        service = new DepartmentImportService(departments, Validation.buildDefaultValidatorFactory().getValidator());
        given(departments.list()).willReturn(List.of(HEALTH));
    }

    private List<Row> preview(String text) {
        return service.preview(text.getBytes(StandardCharsets.UTF_8)).rows();
    }

    @Test
    void previewTellsNewRowsFromExistingAndRepeatedOnes() {
        assertThat(preview("Назва\n Канцелярія \nВІДДІЛ  охорони здоров’я\n\nканцелярія\n")).containsExactly(
                new Row(2, Status.NEW, "Канцелярія", null, null, null, null),
                new Row(3, Status.EXISTING, "ВІДДІЛ  охорони здоров’я", null, null, HEALTH, null),
                new Row(5, Status.DUPLICATE, "канцелярія", null, null, null, 2));
        verify(departments, never()).create(any(), anyInt());
    }

    @Test
    void tooLongNamesAreInvalid() {
        String name = "a".repeat(256);
        assertThat(preview("name\n" + name)).containsExactly(
                new Row(2, Status.INVALID, name, null, "Назва має містити від 1 до 255 символів", null, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Назва", "ПІДРОЗДІЛ", "Назва підрозділу", "Відділ", "name", "department"})
    void findsTheColumnByItsHeader(String header) {
        assertThat(preview("Код;" + header + "\n1;Канцелярія")).extracting(Row::name).containsExactly("Канцелярія");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Скорочення", "Скорочена назва", "Коротка назва", "Абревіатура", "short_name"})
    void readsTheShortNameIfThereIsOne(String header) {
        assertThat(preview("Назва;" + header + "\nКанцелярія; КАНЦ \nБібліотека;\n;БІБ\nАрхів;" + "a".repeat(51)))
                .extracting(Row::status, Row::shortName, Row::error).containsExactly(
                        tuple(Status.NEW, "КАНЦ", null),
                        tuple(Status.NEW, null, null),
                        tuple(Status.INVALID, "БІБ", "Назва має містити від 1 до 255 символів"),
                        tuple(Status.INVALID, "a".repeat(51), "Скорочення має містити до 50 символів"));
    }

    @Test
    void rejectsAFileWithoutTheColumn() {
        assertThatThrownBy(() -> preview("Канцелярія\nБухгалтерія"))
                .hasMessage(ErrorCode.IMPORT_DEPARTMENT_COLUMN_MISSING.message());
    }

    @Test
    void confirmCreatesEveryRow() {
        var lawyer = new DepartmentRequests.Save("Канцелярія", null);
        var driver = new DepartmentRequests.Save("Бібліотека", null);

        assertThat(service.confirm(new DepartmentImportRequests.Confirm(List.of(lawyer, driver)), ACTOR))
                .isEqualTo(new DepartmentImportResponses.Result(2));
        verify(departments).create(lawyer, ACTOR);
        verify(departments).create(driver, ACTOR);
    }
}
