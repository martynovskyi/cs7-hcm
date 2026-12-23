package com.cs7.hcm.people.person;

import com.cs7.hcm.shared.UtcTime;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** JSON bodies returned by the people API. */
final class PersonResponses {

    private PersonResponses() {}

    record Summary(
            int id, String surname, String name, String patronymic, @JsonProperty("birth_date") LocalDate birthDate) {
        static Summary of(Person p) {
            return new Summary(p.getId(), p.getSurname(), p.getName(), p.getPatronymic(), p.getBirthDate());
        }
    }

    record PageOf(List<Summary> data, long total, int page, int limit) {}

    record Detail(
            int id,
            String surname,
            String name,
            String patronymic,
            @JsonProperty("birth_date") LocalDate birthDate,
            @JsonProperty("created_at") @JsonFormat(pattern = UtcTime.JSON_PATTERN) LocalDateTime createdAt,
            @JsonProperty("created_by") int createdBy,
            @JsonProperty("updated_at") @JsonFormat(pattern = UtcTime.JSON_PATTERN) LocalDateTime updatedAt,
            @JsonProperty("updated_by") int updatedBy) {
        static Detail of(Person p) {
            return new Detail(
                    p.getId(), p.getSurname(), p.getName(), p.getPatronymic(), p.getBirthDate(),
                    p.getCreatedAt(), p.getCreatedBy(), p.getUpdatedAt(), p.getUpdatedBy());
        }
    }
}
