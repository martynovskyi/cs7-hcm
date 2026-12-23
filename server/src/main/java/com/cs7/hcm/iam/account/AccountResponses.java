package com.cs7.hcm.iam.account;

import com.cs7.hcm.shared.UtcTime;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;

/** JSON bodies returned by the accounts API. */
final class AccountResponses {

    private AccountResponses() {}

    record Summary(int id, String login, String name, String surname, String email, AccountStatus status) {
        static Summary of(Account a) {
            return new Summary(a.getId(), a.getLogin(), a.getName(), a.getSurname(), a.getEmail(), a.getStatus());
        }
    }

    record PageOf(List<Summary> data, long total, int page, int limit) {}

    record Detail(
            int id,
            String login,
            String name,
            String surname,
            String email,
            AccountStatus status,
            @JsonProperty("created_at") @JsonFormat(pattern = UtcTime.JSON_PATTERN) LocalDateTime createdAt,
            @JsonProperty("created_by") int createdBy,
            @JsonProperty("updated_at") @JsonFormat(pattern = UtcTime.JSON_PATTERN) LocalDateTime updatedAt,
            @JsonProperty("updated_by") int updatedBy,
            List<String> roles) {
        static Detail of(Account a, List<String> roles) {
            return new Detail(
                    a.getId(), a.getLogin(), a.getName(), a.getSurname(), a.getEmail(), a.getStatus(),
                    a.getCreatedAt(), a.getCreatedBy(), a.getUpdatedAt(), a.getUpdatedBy(), roles);
        }
    }

    record Saved(
            int id,
            String login,
            String name,
            String surname,
            String email,
            @JsonProperty("created_at") @JsonFormat(pattern = UtcTime.JSON_PATTERN) LocalDateTime createdAt) {
        static Saved of(Account a) {
            return new Saved(a.getId(), a.getLogin(), a.getName(), a.getSurname(), a.getEmail(), a.getCreatedAt());
        }
    }

    record Status(AccountStatus status) {}

    record Roles(List<String> roles) {}

    /** @param permissions authorities, e.g. {@code account:read}, or {@code person:read:own} for a narrow scope */
    record Permissions(List<String> permissions) {}
}
