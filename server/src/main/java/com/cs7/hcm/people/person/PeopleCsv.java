package com.cs7.hcm.people.person;

import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.CsvTable;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Reads people from a CSV file. */
final class PeopleCsv {

    enum Column {
        SURNAME,
        NAME,
        PATRONYMIC,
        BIRTH_DATE
    }

    private static final Map<Column, List<String>> HEADERS = Map.of(
            Column.SURNAME, List.of("прізвище", "surname", "last name"),
            Column.NAME, List.of("ім'я", "name", "first name"),
            Column.PATRONYMIC, List.of("по батькові", "patronymic", "middle name"),
            Column.BIRTH_DATE, List.of("дата народження", "birth date", "date of birth"));

    private PeopleCsv() {}

    static List<CsvTable.Row<Column>> read(byte[] file) {
        return CsvTable.read(
                file, HEADERS, Set.of(Column.SURNAME, Column.NAME), ErrorCode.IMPORT_COLUMNS_MISSING);
    }
}
