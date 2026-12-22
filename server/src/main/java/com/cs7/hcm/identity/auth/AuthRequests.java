package com.cs7.hcm.identity.auth;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/** JSON bodies accepted by the auth API. */
final class AuthRequests {

    private static final String REQUIRED = "Некоректний запит";

    private AuthRequests() {}

    record Login(@NotEmpty(message = REQUIRED) String login, @NotEmpty(message = REQUIRED) String password) {}

    record Refresh(@NotEmpty(message = REQUIRED) String refreshToken) {}

    record Logout(@Size(min = 1, message = REQUIRED) String refreshToken) {}
}
