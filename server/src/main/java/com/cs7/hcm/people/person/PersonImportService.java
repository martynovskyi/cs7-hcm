package com.cs7.hcm.people.person;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import com.cs7.hcm.people.person.PersonImportResponses.Status;
import com.cs7.hcm.shared.CsvTable;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Imports people in two steps: a preview of the file, then the rows with the user's decisions. The
 * file is not kept in between, so an abandoned import leaves no personal data behind.
 */
@Service
@Transactional
public class PersonImportService {

    private static final Logger log = LoggerFactory.getLogger(PersonImportService.class);
    private static final String DATE_FORMAT = "Некоректна дата народження. Потрібен формат ДД.ММ.РРРР";
    private static final DateTimeFormatter UKRAINIAN_DATE =
            DateTimeFormatter.ofPattern("d.M.uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final PersonService people;
    private final Validator validator;

    PersonImportService(PersonService people, Validator validator) {
        this.people = people;
        this.validator = validator;
    }

    /** Changes nothing. */
    @Transactional(readOnly = true)
    PersonImportResponses.Preview preview(byte[] file) {
        List<CsvTable.Row<PeopleCsv.Column>> rows = PeopleCsv.read(file);
        Map<String, List<PersonResponses.Summary>> existing =
                people.listAll().stream().collect(Collectors.groupingBy(p -> matchKey(p.surname(), p.name())));
        Map<String, Integer> firstLines = new HashMap<>();

        List<PersonImportResponses.Row> result = new ArrayList<>();
        for (CsvTable.Row<PeopleCsv.Column> row : rows) result.add(check(row, existing, firstLines));
        return new PersonImportResponses.Preview(result);
    }

    /** All or nothing: if one row fails, none is saved. */
    PersonImportResponses.Result confirm(PersonImportRequests.Confirm input, int importedBy) {
        Set<Integer> updated = new HashSet<>();
        for (PersonImportRequests.Row row : input.rows()) {
            if (row.personId() == null) {
                people.create(row.person(), importedBy);
                continue;
            }
            if (!updated.add(row.personId())) {
                throw new AppException(HttpStatus.BAD_REQUEST, ErrorCode.IMPORT_SAME_PERSON);
            }
            PersonResponses.Detail current = people.findById(row.personId());
            people.update(
                    row.personId(), merge(row.person(), current.patronymic(), current.birthDate()), importedBy);
        }

        var result = new PersonImportResponses.Result(input.rows().size() - updated.size(), updated.size());
        log.atInfo()
                .addKeyValue("created", result.created())
                .addKeyValue("updated", result.updated())
                .addKeyValue("importedBy", importedBy)
                .log("People imported");
        return result;
    }

    private PersonImportResponses.Row check(
            CsvTable.Row<PeopleCsv.Column> row, Map<String, List<PersonResponses.Summary>> existing, Map<String, Integer> firstLines) {
        Map<PeopleCsv.Column, String> values = row.values();
        String rawDate = values.get(PeopleCsv.Column.BIRTH_DATE);
        LocalDate birthDate = rawDate == null ? null : parseDate(rawDate);
        PersonRequests.Save person = new PersonRequests.Save(
                values.get(PeopleCsv.Column.SURNAME),
                values.get(PeopleCsv.Column.NAME),
                values.get(PeopleCsv.Column.PATRONYMIC),
                birthDate);

        String error = firstError(person);
        if (error == null && rawDate != null && birthDate == null) error = DATE_FORMAT;
        if (error != null) return toRow(row.line(), Status.INVALID, person, rawDate, error, List.of(), null);

        String key = matchKey(person.surname(), person.name());
        List<PersonResponses.Summary> matches = existing.getOrDefault(key, List.of());
        Integer duplicateOf = firstLines.putIfAbsent(key, row.line());

        Status status = Status.NEW;
        if (matches.size() == 1 && addsNothing(person, matches.getFirst())) status = Status.UNCHANGED;
        else if (!matches.isEmpty()) status = Status.CONFLICT;
        else if (duplicateOf != null) status = Status.DUPLICATE;
        return toRow(row.line(), status, person, rawDate, null, matches, duplicateOf);
    }

    private static PersonImportResponses.Row toRow(
            int line, Status status, PersonRequests.Save person, String rawDate, String error,
            List<PersonResponses.Summary> matches, Integer duplicateOf) {
        return new PersonImportResponses.Row(
                line, status, person.surname(), person.name(), person.patronymic(),
                person.birthDate() == null ? rawDate : person.birthDate().toString(),
                error, matches, duplicateOf);
    }

    // The topmost field's message, as for a form.
    private String firstError(PersonRequests.Save person) {
        Set<ConstraintViolation<PersonRequests.Save>> violations = validator.validate(person);
        for (String field : List.of("surname", "name", "patronymic", "birthDate")) {
            for (var violation : violations) {
                if (violation.getPropertyPath().toString().equals(field)) return violation.getMessage();
            }
        }
        return null;
    }

    // People with the same surname and name may be the same person; the user decides. `comparable`
    // leaves no line breaks, so the separator cannot be part of a name.
    private static String matchKey(String surname, String name) {
        return CsvTable.comparable(surname) + '\n' + CsvTable.comparable(name);
    }

    private static boolean addsNothing(PersonRequests.Save person, PersonResponses.Summary existing) {
        return merge(person, existing.patronymic(), existing.birthDate())
                .equals(new PersonRequests.Save(
                        existing.surname(), existing.name(), existing.patronymic(), existing.birthDate()));
    }

    // An empty cell means "not known", so it does not erase what is already there.
    private static PersonRequests.Save merge(PersonRequests.Save person, String patronymic, LocalDate birthDate) {
        return new PersonRequests.Save(
                person.surname(),
                person.name(),
                person.patronymic() == null ? patronymic : person.patronymic(),
                person.birthDate() == null ? birthDate : person.birthDate());
    }

    private static LocalDate parseDate(String value) {
        for (DateTimeFormatter format : List.of(UKRAINIAN_DATE, DateTimeFormatter.ISO_LOCAL_DATE)) {
            try {
                return LocalDate.parse(value, format);
            } catch (DateTimeParseException e) {
                // try the next format
            }
        }
        return null;
    }
}
