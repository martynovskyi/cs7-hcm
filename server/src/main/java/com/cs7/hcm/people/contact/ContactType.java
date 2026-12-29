package com.cs7.hcm.people.contact;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

enum ContactType {
    PHONE,
    EMAIL,
    MESSENGER,
    OTHER;

    /** Lower case, as stored in the database and sent to the client. */
    @JsonValue
    String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    static ContactType of(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }

    @Converter(autoApply = true)
    static class DbConverter implements AttributeConverter<ContactType, String> {

        @Override
        public String convertToDatabaseColumn(ContactType type) {
            return type == null ? null : type.value();
        }

        @Override
        public ContactType convertToEntityAttribute(String value) {
            return value == null ? null : of(value);
        }
    }
}
