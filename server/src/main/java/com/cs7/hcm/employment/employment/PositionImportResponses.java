package com.cs7.hcm.employment.employment;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.List;
import java.util.Locale;

/** JSON bodies returned by the positions import API. */
final class PositionImportResponses {

    private PositionImportResponses() {}

    record Preview(List<Row> rows) {}

    /**
     * @param error why the row cannot be imported; only for {@code invalid}
     * @param existing the position that has this name; only for {@code existing}
     * @param duplicateOf line of an earlier row with this name; only for {@code duplicate}
     */
    record Row(
            int line,
            Status status,
            String name,
            String error,
            PositionResponses.Summary existing,
            @JsonProperty("duplicate_of") Integer duplicateOf) {}

    enum Status {
        NEW,
        /** There is such a position already. */
        EXISTING,
        /** Repeats an earlier row of the file. */
        DUPLICATE,
        INVALID;

        @JsonValue
        String value() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    record Result(int created) {}
}
