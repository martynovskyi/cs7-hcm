package com.cs7.hcm.shared;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

/** Whether a position or a department is in use. */
public enum ActiveStatus {
    ACTIVE,
    /** Not used any more: stays in the employments that have it, but cannot be chosen for others. */
    INACTIVE;

    /** Lower case, as stored in the database and sent to the client. */
    @JsonValue
    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static ActiveStatus of(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }

    @Converter(autoApply = true)
    static class DbConverter implements AttributeConverter<ActiveStatus, String> {

        @Override
        public String convertToDatabaseColumn(ActiveStatus status) {
            return status == null ? null : status.value();
        }

        @Override
        public ActiveStatus convertToEntityAttribute(String value) {
            return value == null ? null : of(value);
        }
    }
}
