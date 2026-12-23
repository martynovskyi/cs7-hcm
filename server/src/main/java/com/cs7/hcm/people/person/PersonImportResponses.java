package com.cs7.hcm.people.person;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.Locale;

/** JSON bodies returned by the people import API. */
final class PersonImportResponses {

    private PersonImportResponses() {}

    record Preview(List<Row> rows) {}

    /**
     * @param error why the row cannot be imported; only for {@code invalid}
     * @param matches existing people this may be
     * @param duplicateOf line of an earlier row that may be the same person
     */
    record Row(
            int line,
            Status status,
            String surname,
            String name,
            String patronymic,
            @JsonProperty("birth_date") String birthDate,
            String error,
            List<PersonResponses.Summary> matches,
            @JsonProperty("duplicate_of") Integer duplicateOf) {}

    enum Status {
        NEW,
        /** May be an existing person. */
        CONFLICT,
        /** Is an existing person and adds nothing to their data. */
        UNCHANGED,
        /** May be the same person as an earlier row of the file. */
        DUPLICATE,
        INVALID;

        @JsonValue
        String value() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    record Result(int created, int updated) {}
}
