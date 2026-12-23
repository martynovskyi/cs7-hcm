package com.cs7.hcm.shared;

import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Locale;

/** Whose records a permission covers. Ordered from narrowest to widest: {@code Grant} compares them. */
public enum Scope {
    /** Only the records of the person linked to the account. */
    OWN,
    ALL;

    /** Lower case, as stored in the database and sent to the client. */
    @JsonValue
    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Scope of(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }
}
