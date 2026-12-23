package com.cs7.hcm.people.person;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.people.person.PersonImportResponses.Status;
import jakarta.validation.Validation;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PersonImportServiceTest {

    private static final int ACTOR = 7;
    private static final LocalDate BORN = LocalDate.of(1990, 5, 1);
    private static final PersonResponses.Summary IVAN =
            new PersonResponses.Summary(5, "Петренко", "Іван", "Олексійович", BORN);

    @Mock PersonService people;
    private PersonImportService service;

    @BeforeEach
    void setUp() {
        service = new PersonImportService(
                people, Validation.buildDefaultValidatorFactory().getValidator());
        given(people.listAll()).willReturn(List.of(IVAN));
    }

    private List<PersonImportResponses.Row> preview(String... lines) {
        String text = "surname,name,patronymic,birth_date\n" + String.join("\n", lines);
        return service.preview(text.getBytes(StandardCharsets.UTF_8)).rows();
    }

    private Status statusOf(String line) {
        return preview(line).getFirst().status();
    }

    @Test
    void previewTellsNewRowsFromConflicts() {
        var rows = preview("Шевчук,Олена,,", "ПЕТРЕНКО,іван,,2.6.1991");

        assertThat(rows).containsExactly(
                new PersonImportResponses.Row(2, Status.NEW, "Шевчук", "Олена", null, null, null, List.of(), null),
                new PersonImportResponses.Row(
                        3, Status.CONFLICT, "ПЕТРЕНКО", "іван", null, "1991-06-02", null, List.of(IVAN), null));
        verify(people, never()).create(any(), anyInt());
        verify(people, never()).update(anyInt(), any(), anyInt());
    }

    @Test
    void rowsThatAddNothingAreUnchanged() {
        assertThat(statusOf("Петренко,Іван,Олексійович,1990-05-01")).isEqualTo(Status.UNCHANGED);
        assertThat(statusOf("Петренко,Іван,,")).isEqualTo(Status.UNCHANGED);

        // With several candidates only the user can tell which one it is.
        given(people.listAll()).willReturn(List.of(IVAN, new PersonResponses.Summary(6, "Петренко", "Іван", null, null)));
        assertThat(preview("Петренко,Іван,,").getFirst())
                .returns(Status.CONFLICT, PersonImportResponses.Row::status)
                .satisfies(r -> assertThat(r.matches()).hasSize(2));
    }

    @Test
    void repeatedRowsOfTheFileAreDuplicates() {
        var rows = preview("Шевчук,Олена,,", "Шевчук,Олена,Іванівна,", "Петренко,Іван,Інший,", "Петренко,Іван,Третій,");

        assertThat(rows).extracting(PersonImportResponses.Row::status)
                .containsExactly(Status.NEW, Status.DUPLICATE, Status.CONFLICT, Status.CONFLICT);
        assertThat(rows).extracting(PersonImportResponses.Row::duplicateOf).containsExactly(null, 2, null, 4);
    }

    @Test
    void comparesSurnameAndNameOnlyIgnoringCaseSpacesAndKindOfApostrophe() {
        given(people.listAll()).willReturn(List.of(new PersonResponses.Summary(6, "Лук'яненко", "Анна Марія", null, BORN)));

        assertThat(statusOf("ЛУК’ЯНЕНКО,анна  марія,Інша,01.01.2000")).isEqualTo(Status.CONFLICT);
        assertThat(statusOf("Лук'яненко,Анна,,01.05.1990")).isEqualTo(Status.NEW);
        assertThat(statusOf("Інша,Анна Марія,,01.05.1990")).isEqualTo(Status.NEW);
    }

    @Test
    void invalidRowsSayWhyAndKeepTheirText() {
        var rows = preview(",Іван,,", "Петренко,,,", "Петренко,Іван,,31.02.1990", "Петренко,Іван,,05/01/90", "Петренко,Іван,,01.01.2990");

        assertThat(rows).allSatisfy(r -> assertThat(r.status()).isEqualTo(Status.INVALID));
        assertThat(rows).extracting(PersonImportResponses.Row::error).containsExactly(
                "Прізвище має містити від 1 до 255 символів",
                "Ім'я має містити від 1 до 255 символів",
                "Некоректна дата народження. Потрібен формат ДД.ММ.РРРР",
                "Некоректна дата народження. Потрібен формат ДД.ММ.РРРР",
                "Дата народження має бути не раніше 01.01.1900 і не в майбутньому");
        assertThat(rows.get(2).birthDate()).isEqualTo("31.02.1990");
    }

    @Test
    void confirmCreatesAndUpdatesKeepingWhatTheFileDoesNotKnow() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 0, 0);
        given(people.findById(5)).willReturn(
                new PersonResponses.Detail(5, "Петренко", "Іван", "Олексійович", BORN, now, 1, now, 1));
        var olena = new PersonRequests.Save("Шевчук", "Олена", null, null);
        var ivan = new PersonRequests.Save("Петренко", "Ян", null, LocalDate.of(1991, 6, 2));

        var result = service.confirm(new PersonImportRequests.Confirm(List.of(
                new PersonImportRequests.Row(null, olena), new PersonImportRequests.Row(5, ivan))), ACTOR);

        assertThat(result).isEqualTo(new PersonImportResponses.Result(1, 1));
        verify(people).create(olena, ACTOR);
        verify(people).update(
                5, new PersonRequests.Save("Петренко", "Ян", "Олексійович", LocalDate.of(1991, 6, 2)), ACTOR);
    }

    @Test
    void onePersonCannotBeUpdatedTwice() {
        LocalDateTime now = LocalDateTime.of(2026, 1, 1, 0, 0);
        given(people.findById(5)).willReturn(new PersonResponses.Detail(5, "a", "b", null, null, now, 1, now, 1));
        var row = new PersonImportRequests.Row(5, new PersonRequests.Save("a", "b", null, null));

        assertThatThrownBy(() -> service.confirm(new PersonImportRequests.Confirm(List.of(row, row)), ACTOR))
                .hasMessage(ErrorCode.IMPORT_SAME_PERSON.message());
    }
}
