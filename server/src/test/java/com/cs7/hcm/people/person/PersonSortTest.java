package com.cs7.hcm.people.person;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Order;

class PersonSortTest {

    @Test
    void sortsByFullNameInEitherDirection() {
        assertThat(PersonSort.of("full_name", "asc")).isEqualTo(Sort.by("surname", "name", "id"));
        assertThat(PersonSort.of("full_name", "desc"))
                .isEqualTo(Sort.by(Order.desc("surname"), Order.desc("name"), Order.asc("id")));
    }

    @Test
    void sortsByBirthDateWithMissingOnesLastThenByName() {
        assertThat(PersonSort.of("birth_date", "asc")).isEqualTo(Sort.by(
                Order.asc("birthDate").nullsLast(), Order.asc("surname"), Order.asc("name"), Order.asc("id")));
        assertThat(PersonSort.of("birth_date", "desc")).isEqualTo(Sort.by(
                Order.desc("birthDate").nullsLast(), Order.asc("surname"), Order.asc("name"), Order.asc("id")));
    }

    @Test
    void unknownValuesFallBackToTheDefault() {
        assertThat(PersonSort.of(null, null)).isEqualTo(Sort.by("surname", "name", "id"));
        assertThat(PersonSort.of("createdBy", "x")).isEqualTo(Sort.by("surname", "name", "id"));
    }
}
