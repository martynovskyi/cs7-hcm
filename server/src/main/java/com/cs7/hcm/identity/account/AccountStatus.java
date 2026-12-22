package com.cs7.hcm.identity.account;

import com.fasterxml.jackson.annotation.JsonValue;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Locale;

public enum AccountStatus {
    NEW,
    ACTIVE,
    DISABLED;

    /** Lower case, as stored in the database and sent to the client. */
    @JsonValue
    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    static AccountStatus of(String value) {
        return valueOf(value.toUpperCase(Locale.ROOT));
    }

    @Converter(autoApply = true)
    static class DbConverter implements AttributeConverter<AccountStatus, String> {

        @Override
        public String convertToDatabaseColumn(AccountStatus status) {
            return status == null ? null : status.value();
        }

        @Override
        public AccountStatus convertToEntityAttribute(String value) {
            return value == null ? null : of(value);
        }
    }
}
