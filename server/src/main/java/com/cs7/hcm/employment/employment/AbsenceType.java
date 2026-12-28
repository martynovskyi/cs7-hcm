package com.cs7.hcm.employment.employment;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

/** Kind of days off. Only a vacation is what a VacationBalance is about. */
enum AbsenceType {
    VACATION,
    SICK,
    UNPAID,
    OTHER;

    /** Lower case, as stored in the database and sent to the client. */
    @JsonValue
    String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    static AbsenceType of(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }

    @Converter(autoApply = true)
    static class DbConverter implements AttributeConverter<AbsenceType, String> {

        @Override
        public String convertToDatabaseColumn(AbsenceType type) {
            return type == null ? null : type.value();
        }

        @Override
        public AbsenceType convertToEntityAttribute(String value) {
            return value == null ? null : of(value);
        }
    }
}
