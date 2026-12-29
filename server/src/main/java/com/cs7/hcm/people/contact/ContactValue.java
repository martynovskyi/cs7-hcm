package com.cs7.hcm.people.contact;

import com.cs7.hcm.errors.AppException;
import com.cs7.hcm.errors.ErrorCode;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

/**
 * Checks what was entered as a contact and brings it to the form it is stored in, so that the same phone is
 * always written the same way. The client has the same rules in contact.format.ts.
 */
final class ContactValue {

    private static final int MAX_LENGTH = 255;

    // Spaces, brackets, dots and dashes people put into phone numbers.
    private static final Pattern PHONE_SEPARATORS = Pattern.compile("[\\s\\u00A0().\\-\\u2013]");
    private static final Pattern UKRAINIAN_PHONE = Pattern.compile("\\+380[1-9][0-9]{8}");
    private static final Pattern FOREIGN_PHONE = Pattern.compile("\\+(?!380)[1-9][0-9]{6,14}");
    // Such as 102 or an extension inside the organization.
    private static final Pattern SHORT_PHONE = Pattern.compile("[0-9]{3,6}");

    private static final Pattern EMAIL = Pattern.compile("(?!\\.)(?!.*\\.\\.)[^\\s@<>(),;:\"\\[\\]\\\\]*[^\\s@<>(),;:\"\\[\\]\\\\.]"
            + "@(?:[\\p{L}\\p{N}](?:[\\p{L}\\p{N}-]*[\\p{L}\\p{N}])?\\.)+\\p{L}{2,}");

    private static final Pattern LINK = Pattern.compile("https?://[^\\s/.]+\\.[^\\s]+");
    private static final Pattern LINK_WITHOUT_SCHEME = Pattern.compile("(?:t\\.me|wa\\.me|m\\.me|signal\\.me)/[^\\s]+");
    private static final Pattern USERNAME = Pattern.compile("(?=.*\\p{L})@?[\\p{L}\\p{N}_.:#-]{2,64}");

    private ContactValue() {}

    static String normalize(ContactType type, String value) {
        String normalized = switch (type) {
            case PHONE -> phone(value);
            case EMAIL -> email(value);
            case MESSENGER -> messenger(value);
            case OTHER -> value;
        };
        if (normalized == null || normalized.length() > MAX_LENGTH) {
            throw new AppException(HttpStatus.BAD_REQUEST, switch (type) {
                case PHONE -> ErrorCode.CONTACT_PHONE_INVALID;
                case EMAIL -> ErrorCode.CONTACT_EMAIL_INVALID;
                case MESSENGER -> ErrorCode.CONTACT_MESSENGER_INVALID;
                case OTHER -> ErrorCode.INVALID_REQUEST;
            });
        }
        return normalized;
    }

    private static String phone(String value) {
        String compact = PHONE_SEPARATORS.matcher(value).replaceAll("");
        return SHORT_PHONE.matcher(compact).matches() ? compact : fullPhone(value);
    }

    // With the country code. A number without one is taken for a Ukrainian one.
    private static String fullPhone(String value) {
        String phone = PHONE_SEPARATORS.matcher(value).replaceAll("");
        if (phone.startsWith("00")) phone = "+" + phone.substring(2);
        else if (phone.length() == 10 && phone.startsWith("0")) phone = "+38" + phone;
        else if (phone.length() == 12 && phone.startsWith("380")) phone = "+" + phone;
        return UKRAINIAN_PHONE.matcher(phone).matches() || FOREIGN_PHONE.matcher(phone).matches() ? phone : null;
    }

    // Only the domain ignores case for sure.
    private static String email(String value) {
        if (!EMAIL.matcher(value).matches()) return null;
        int at = value.indexOf('@');
        return value.substring(0, at) + value.substring(at).toLowerCase(Locale.ROOT);
    }

    // A link, a phone number or a username.
    private static String messenger(String value) {
        if (LINK.matcher(value).matches()) return value;
        if (LINK_WITHOUT_SCHEME.matcher(value).matches()) return "https://" + value;
        String phone = fullPhone(value);
        if (phone != null) return phone;
        return USERNAME.matcher(value).matches() ? value : null;
    }
}
