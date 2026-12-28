package com.cs7.hcm.employment.employment;

import com.cs7.hcm.employment.employment.PositionImportResponses.Status;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.shared.CsvTable;
import jakarta.validation.Validator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Imports positions in two steps: a preview of the file, then the rows the user confirms. A position is
 * only a name, so there is nothing to update: those that exist already are left as they are.
 */
@Service
@Transactional
public class PositionImportService {

    private static final Logger log = LoggerFactory.getLogger(PositionImportService.class);

    private enum Column {
        NAME
    }

    private static final Map<Column, List<String>> HEADERS =
            Map.of(Column.NAME, List.of("назва", "посада", "назва посади", "name", "title", "job title", "position"));

    private final PositionService positions;
    private final Validator validator;

    PositionImportService(PositionService positions, Validator validator) {
        this.positions = positions;
        this.validator = validator;
    }

    /** Changes nothing. */
    @Transactional(readOnly = true)
    PositionImportResponses.Preview preview(byte[] file) {
        var rows = CsvTable.read(file, HEADERS, Set.of(Column.NAME), ErrorCode.IMPORT_POSITION_COLUMN_MISSING);
        Map<String, PositionResponses.Summary> existing = new HashMap<>();
        for (var position : positions.list()) existing.putIfAbsent(CsvTable.comparable(position.name()), position);
        Map<String, Integer> firstLines = new HashMap<>();

        List<PositionImportResponses.Row> result = new ArrayList<>();
        for (var row : rows) result.add(check(row.line(), row.values().get(Column.NAME), existing, firstLines));
        return new PositionImportResponses.Preview(result);
    }

    /** All or nothing: if one row fails, none is saved. */
    PositionImportResponses.Result confirm(PositionImportRequests.Confirm input, int importedBy) {
        for (PositionRequests.Save row : input.rows()) positions.create(row, importedBy);
        var result = new PositionImportResponses.Result(input.rows().size());
        log.atInfo()
                .addKeyValue("created", result.created())
                .addKeyValue("importedBy", importedBy)
                .log("Positions imported");
        return result;
    }

    private PositionImportResponses.Row check(
            int line, String name, Map<String, PositionResponses.Summary> existing, Map<String, Integer> firstLines) {
        var violations = validator.validate(new PositionRequests.Save(name));
        if (!violations.isEmpty()) {
            String error = violations.iterator().next().getMessage();
            return new PositionImportResponses.Row(line, Status.INVALID, name, error, null, null);
        }

        String key = CsvTable.comparable(name);
        PositionResponses.Summary match = existing.get(key);
        if (match != null) return new PositionImportResponses.Row(line, Status.EXISTING, name, null, match, null);
        Integer duplicateOf = firstLines.putIfAbsent(key, line);
        Status status = duplicateOf == null ? Status.NEW : Status.DUPLICATE;
        return new PositionImportResponses.Row(line, status, name, null, null, duplicateOf);
    }
}
