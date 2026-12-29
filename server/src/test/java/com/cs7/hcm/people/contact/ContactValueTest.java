package com.cs7.hcm.people.contact;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The same cases are in contact.format.spec.ts. */
class ContactValueTest {

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "PHONE     | +380 (44) 000-00-01      | +380440000001",
        "PHONE     | 044 000 00 01            | +380440000001",
        "PHONE     | 380440000001             | +380440000001",
        "PHONE     | 00380440000001           | +380440000001",
        "PHONE     | +48 12 000 00 00         | +48120000000",
        "PHONE     | 102                      | 102",
        "PHONE     | 12-34                    | 1234",
        "EMAIL     | Ivan.P+hr@Example.COM    | Ivan.P+hr@example.com",
        "EMAIL     | ivan@пошта.укр           | ivan@пошта.укр",
        "MESSENGER | @ivan_p                  | @ivan_p",
        "MESSENGER | ivan.42                  | ivan.42",
        "MESSENGER | 044 000 00 01            | +380440000001",
        "MESSENGER | https://t.me/ivan        | https://t.me/ivan",
        "MESSENGER | t.me/ivan                | https://t.me/ivan",
        "OTHER     | вул. Прикладна, 1        | вул. Прикладна, 1",
    })
    void bringsValuesToOneForm(ContactType type, String value, String expected) {
        assertThat(ContactValue.normalize(type, value)).isEqualTo(expected);
        assertThat(ContactValue.normalize(type, expected)).isEqualTo(expected);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "PHONE     | 12",
        "PHONE     | 44 000 00 01",
        "PHONE     | +380 44 000 00",
        "PHONE     | +380 044 000 00 01",
        "PHONE     | +1234567890123456",
        "PHONE     | 044 000 00 0a",
        "PHONE     | 044+0000001",
        "PHONE     | ivan@example.com",
        "EMAIL     | ivan",
        "EMAIL     | ivan@example",
        "EMAIL     | iv an@example.com",
        "EMAIL     | a@b@example.com",
        "EMAIL     | .ivan@example.com",
        "EMAIL     | ivan.@example.com",
        "EMAIL     | iv..an@example.com",
        "EMAIL     | ivan@-example.com",
        "EMAIL     | ivan@example..com",
        "MESSENGER | @",
        "MESSENGER | 12345",
        "MESSENGER | ivan petrenko",
        "MESSENGER | javascript:alert(1)",
        "MESSENGER | https://localhost",
    })
    void rejectsValuesThatDoNotFitTheType(ContactType type, String value) {
        ErrorCode expected = switch (type) {
            case PHONE -> ErrorCode.CONTACT_PHONE_INVALID;
            case EMAIL -> ErrorCode.CONTACT_EMAIL_INVALID;
            default -> ErrorCode.CONTACT_MESSENGER_INVALID;
        };
        assertThatThrownBy(() -> ContactValue.normalize(type, value))
                .isInstanceOfSatisfying(AppException.class, e -> assertThat(e.code()).isEqualTo(expected));
    }

    @Test
    void anAddedSchemeMustNotMakeALinkTooLong() {
        assertThatThrownBy(() -> ContactValue.normalize(ContactType.MESSENGER, "t.me/" + "a".repeat(250)))
                .isInstanceOf(AppException.class);
    }
}
