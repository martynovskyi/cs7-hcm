package com.cs7.hcm.people.person;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.HttpStatus;

/**
 * Reads people from a CSV file as spreadsheets save it: comma, semicolon or tab separated, in UTF-8 or
 * windows-1251 (Excel's default in Ukraine). Columns are found by their header, in any order.
 */
final class PeopleCsv {

    static final int MAX_ROWS = 5000;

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

    /**
     * @param line row number as a spreadsheet shows it
     * @param values trimmed; blank and missing ones are absent
     */
    record Row(int line, Map<Column, String> values) {}

    static List<Row> read(byte[] file) {
        String text = decode(file);
        // No text file has these: it is something else, e.g. an .xlsx workbook.
        if (text.indexOf('\0') >= 0) throw invalid(ErrorCode.IMPORT_FILE_INVALID);

        List<CSVRecord> records = parse(text);
        if (records.isEmpty()) throw invalid(ErrorCode.IMPORT_FILE_EMPTY);
        Map<Column, Integer> columns = findColumns(records.getFirst());

        List<Row> rows = new ArrayList<>();
        for (int i = 1; i < records.size(); i++) {
            Map<Column, String> values = valuesOf(records.get(i), columns);
            if (!values.isEmpty()) rows.add(new Row(i + 1, values));
        }
        if (rows.isEmpty()) throw invalid(ErrorCode.IMPORT_FILE_EMPTY);
        if (rows.size() > MAX_ROWS) throw invalid(ErrorCode.IMPORT_TOO_MANY_ROWS);
        return rows;
    }

    private static String decode(byte[] file) {
        String text;
        try {
            text = StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(file)).toString();
        } catch (CharacterCodingException e) {
            text = new String(file, Charset.forName("windows-1251"));
        }
        return text.startsWith("\uFEFF") ? text.substring(1) : text;
    }

    private static List<CSVRecord> parse(String text) {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(delimiter(text))
                .setIgnoreEmptyLines(false) // they count in the row numbers
                .get();
        try (CSVParser parser = CSVParser.parse(text, format)) {
            return parser.getRecords();
        } catch (IOException | UncheckedIOException | IllegalStateException e) {
            throw invalid(ErrorCode.IMPORT_FILE_INVALID);
        }
    }

    // The header names contain none of the delimiters, so the most frequent one is the right one.
    private static char delimiter(String text) {
        String header = text.lines().findFirst().orElse("");
        char best = ',';
        for (char candidate : new char[] {';', '\t'}) {
            if (count(header, candidate) > count(header, best)) best = candidate;
        }
        return best;
    }

    private static long count(String text, char wanted) {
        return text.chars().filter(c -> c == wanted).count();
    }

    private static Map<Column, Integer> findColumns(CSVRecord header) {
        Map<Column, Integer> columns = new EnumMap<>(Column.class);
        for (int i = 0; i < header.size(); i++) {
            String title = comparable(header.get(i)).replace('_', ' ');
            for (var known : HEADERS.entrySet()) {
                if (known.getValue().contains(title)) columns.putIfAbsent(known.getKey(), i);
            }
        }
        if (!columns.containsKey(Column.SURNAME) || !columns.containsKey(Column.NAME)) {
            throw invalid(ErrorCode.IMPORT_COLUMNS_MISSING);
        }
        return columns;
    }

    private static Map<Column, String> valuesOf(CSVRecord row, Map<Column, Integer> columns) {
        Map<Column, String> values = new EnumMap<>(Column.class);
        columns.forEach((field, column) -> {
            // Spreadsheets may leave out trailing empty cells.
            String value = column < row.size() ? row.get(column).strip() : "";
            if (!value.isEmpty()) values.put(field, value);
        });
        return values;
    }

    /** Text reduced to what matters when comparing: no case, extra spaces or kind of apostrophe. */
    static String comparable(String value) {
        return value.strip()
                .replaceAll("\\s+", " ")
                .replaceAll("[’ʼ‘`´]", "'")
                .toLowerCase(Locale.ROOT);
    }

    private static AppException invalid(ErrorCode code) {
        return new AppException(HttpStatus.BAD_REQUEST, code);
    }
}
