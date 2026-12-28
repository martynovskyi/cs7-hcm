package com.cs7.hcm.shared;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.springframework.http.HttpStatus;

/**
 * Reads a CSV file to import as spreadsheets save it: comma, semicolon or tab separated, in UTF-8 or
 * windows-1251 (Excel's default in Ukraine). Columns are found by their header, in any order.
 */
public final class CsvTable {

    public static final int MAX_ROWS = 5000;

    private CsvTable() {}

    /**
     * @param line row number as a spreadsheet shows it
     * @param values trimmed; blank and missing ones are absent
     */
    public record Row<C>(int line, Map<C, String> values) {}

    /**
     * @param headers accepted names of each column, as {@link #comparable} returns them and without underscores
     * @param required columns the file must have
     * @param missing error for a file without them
     */
    public static <C> List<Row<C>> read(
            byte[] file, Map<C, List<String>> headers, Set<C> required, ErrorCode missing) {
        String text = decode(file);
        // No text file has these: it is something else, e.g. an .xlsx workbook.
        if (text.indexOf('\0') >= 0) throw invalid(ErrorCode.IMPORT_FILE_INVALID);

        List<CSVRecord> records = parse(text);
        if (records.isEmpty()) throw invalid(ErrorCode.IMPORT_FILE_EMPTY);
        Map<C, Integer> columns = findColumns(records.getFirst(), headers);
        if (!columns.keySet().containsAll(required)) throw invalid(missing);

        List<Row<C>> rows = new ArrayList<>();
        for (int i = 1; i < records.size(); i++) {
            Map<C, String> values = valuesOf(records.get(i), columns);
            if (!values.isEmpty()) rows.add(new Row<>(i + 1, values));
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

    private static <C> Map<C, Integer> findColumns(CSVRecord header, Map<C, List<String>> headers) {
        Map<C, Integer> columns = new HashMap<>();
        for (int i = 0; i < header.size(); i++) {
            String title = comparable(header.get(i)).replace('_', ' ');
            for (var known : headers.entrySet()) {
                if (known.getValue().contains(title)) columns.putIfAbsent(known.getKey(), i);
            }
        }
        return columns;
    }

    private static <C> Map<C, String> valuesOf(CSVRecord row, Map<C, Integer> columns) {
        Map<C, String> values = new HashMap<>();
        columns.forEach((field, column) -> {
            // Spreadsheets may leave out trailing empty cells.
            String value = column < row.size() ? row.get(column).strip() : "";
            if (!value.isEmpty()) values.put(field, value);
        });
        return values;
    }

    /** Text reduced to what matters when comparing: no case, extra spaces or kind of apostrophe. */
    public static String comparable(String value) {
        return value.strip()
                .replaceAll("\\s+", " ")
                .replaceAll("[’ʼ‘`´]", "'")
                .toLowerCase(Locale.ROOT);
    }

    private static AppException invalid(ErrorCode code) {
        return new AppException(HttpStatus.BAD_REQUEST, code);
    }
}
