package com.cs7.hcm.employment.department;

import com.cs7.hcm.employment.department.DepartmentImportResponses.Status;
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
 * Imports departments in two steps: a preview of the file, then the rows the user confirms. Only adds
 * departments: those that exist already are left as they are, including their short names.
 */
@Service
@Transactional
public class DepartmentImportService {

    private static final Logger log = LoggerFactory.getLogger(DepartmentImportService.class);

    private enum Column {
        NAME,
        SHORT_NAME
    }

    private static final Map<Column, List<String>> HEADERS = Map.of(
            Column.NAME, List.of("назва", "підрозділ", "назва підрозділу", "відділ", "name", "department"),
            Column.SHORT_NAME,
                    List.of("скорочення", "скорочена назва", "коротка назва", "абревіатура", "short name"));

    private final DepartmentService departments;
    private final Validator validator;

    DepartmentImportService(DepartmentService departments, Validator validator) {
        this.departments = departments;
        this.validator = validator;
    }

    /** Changes nothing. */
    @Transactional(readOnly = true)
    DepartmentImportResponses.Preview preview(byte[] file) {
        var rows = CsvTable.read(file, HEADERS, Set.of(Column.NAME), ErrorCode.IMPORT_DEPARTMENT_COLUMN_MISSING);
        Map<String, DepartmentResponses.Summary> existing = new HashMap<>();
        for (var department : departments.list()) existing.putIfAbsent(CsvTable.comparable(department.name()), department);
        Map<String, Integer> firstLines = new HashMap<>();

        List<DepartmentImportResponses.Row> result = new ArrayList<>();
        for (var row : rows) {
            var input = new DepartmentRequests.Save(
                    row.values().get(Column.NAME), row.values().get(Column.SHORT_NAME));
            result.add(check(row.line(), input, existing, firstLines));
        }
        return new DepartmentImportResponses.Preview(result);
    }

    /** All or nothing: if one row fails, none is saved. */
    DepartmentImportResponses.Result confirm(DepartmentImportRequests.Confirm input, int importedBy) {
        for (DepartmentRequests.Save row : input.rows()) departments.create(row, importedBy);
        var result = new DepartmentImportResponses.Result(input.rows().size());
        log.atInfo()
                .addKeyValue("created", result.created())
                .addKeyValue("importedBy", importedBy)
                .log("Departments imported");
        return result;
    }

    private DepartmentImportResponses.Row check(
            int line,
            DepartmentRequests.Save input,
            Map<String, DepartmentResponses.Summary> existing,
            Map<String, Integer> firstLines) {
        String name = input.name();
        String shortName = input.shortName();
        var violations = validator.validate(input);
        if (!violations.isEmpty()) {
            String error = violations.iterator().next().getMessage();
            return new DepartmentImportResponses.Row(line, Status.INVALID, name, shortName, error, null, null);
        }

        String key = CsvTable.comparable(name);
        DepartmentResponses.Summary match = existing.get(key);
        if (match != null) return new DepartmentImportResponses.Row(line, Status.EXISTING, name, shortName, null, match, null);
        Integer duplicateOf = firstLines.putIfAbsent(key, line);
        Status status = duplicateOf == null ? Status.NEW : Status.DUPLICATE;
        return new DepartmentImportResponses.Row(line, status, name, shortName, null, null, duplicateOf);
    }
}
