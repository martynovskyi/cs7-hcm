package com.cs7.hcm.identity.auth;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** JSON bodies accepted by the auth API. */
final class AuthRequests {

    private static final String REQUIRED = "Некоректний запит";

    // PostgreSQL rejects NUL characters in text.
    private static final String NO_NUL = "[^\\x00]*";

    private AuthRequests() {}

    record Login(
            @NotEmpty(message = REQUIRED) @Size(max = 32, message = REQUIRED) @Pattern(regexp = NO_NUL, message = REQUIRED)
                    String login,
            @NotEmpty(message = REQUIRED) @Size(max = 256, message = REQUIRED) String password) {}

    record Refresh(@NotEmpty(message = REQUIRED) @Size(max = 4096, message = REQUIRED) String refreshToken) {}

    record Logout(@Size(min = 1, max = 4096, message = REQUIRED) String refreshToken) {}
}
