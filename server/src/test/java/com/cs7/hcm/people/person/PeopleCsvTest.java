package com.cs7.hcm.people.person;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.CsvTable;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PeopleCsvTest {

    private static final CsvTable.Row<PeopleCsv.Column> IVAN = new CsvTable.Row<>(2, Map.of(
            PeopleCsv.Column.SURNAME, "Петренко", PeopleCsv.Column.NAME, "Іван", PeopleCsv.Column.BIRTH_DATE, "01.05.1990"));

    private static byte[] utf8(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    private static void assertRejected(ErrorCode code, byte[] file) {
        assertThatThrownBy(() -> PeopleCsv.read(file)).hasMessage(code.message());
    }

    @ParameterizedTest
    @ValueSource(strings = {",", ";", "\t"})
    void readsAnyUsualDelimiterAndEncoding(String delimiter) {
        String text = "Прізвище,Ім'я,По батькові,Дата народження\r\n Петренко ,Іван,,01.05.1990\r\n".replace(",", delimiter);

        assertThat(PeopleCsv.read(utf8(text))).containsExactly(IVAN);
        assertThat(PeopleCsv.read(utf8("\uFEFF" + text))).containsExactly(IVAN);
        assertThat(PeopleCsv.read(text.getBytes(Charset.forName("windows-1251")))).containsExactly(IVAN);
    }

    @Test
    void findsColumnsByHeaderInAnyOrderAndIgnoresUnknownOnes() {
        assertThat(PeopleCsv.read(utf8("birth_date,Посада,FIRST NAME,Surname\n01.05.1990,Лікар,Іван,Петренко")))
                .containsExactly(IVAN);
        assertThat(PeopleCsv.read(utf8("ПРІЗВИЩЕ;Ім’я\nПетренко;Іван")).getFirst().values())
                .containsOnlyKeys(PeopleCsv.Column.SURNAME, PeopleCsv.Column.NAME);
    }

    @Test
    void skipsBlankRowsButKeepsSpreadsheetRowNumbers() {
        var rows = PeopleCsv.read(utf8("surname,name\n\n , \n\"Нечуй,\nЛевицький\",Іван\nШевчук\n"));

        assertThat(rows).extracting(CsvTable.Row::line).containsExactly(4, 5);
        assertThat(rows.getFirst().values()).containsEntry(PeopleCsv.Column.SURNAME, "Нечуй,\nЛевицький");
        assertThat(rows.getLast().values()).containsOnlyKeys(PeopleCsv.Column.SURNAME);
    }

    @Test
    void rejectsUnusableFiles() {
        assertRejected(ErrorCode.IMPORT_FILE_INVALID, new byte[] {'P', 'K', 3, 4, 0, 0});
        assertRejected(ErrorCode.IMPORT_FILE_INVALID, utf8("surname,name\n\"x,y"));
        assertRejected(ErrorCode.IMPORT_FILE_EMPTY, utf8(""));
        assertRejected(ErrorCode.IMPORT_FILE_EMPTY, utf8("surname,name\n,\n"));
        assertRejected(ErrorCode.IMPORT_COLUMNS_MISSING, utf8("Петренко,Іван\nШевчук,Олена"));
        assertRejected(ErrorCode.IMPORT_TOO_MANY_ROWS, utf8("surname,name\n" + "a,b\n".repeat(CsvTable.MAX_ROWS + 1)));
        assertThat(PeopleCsv.read(utf8("surname,name\n" + "a,b\n".repeat(CsvTable.MAX_ROWS)))).hasSize(CsvTable.MAX_ROWS);
    }
}
