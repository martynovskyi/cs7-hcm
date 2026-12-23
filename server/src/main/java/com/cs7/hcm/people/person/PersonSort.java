package com.cs7.hcm.people.person;

import org.springframework.data.domain.Sort;

/** Order of the people list. Unknown values fall back to the full name, ascending. */
final class PersonSort {

    private PersonSort() {}

    /**
     * @param field {@code full_name} or {@code birth_date}
     * @param order {@code asc} or {@code desc}
     */
    static Sort of(String field, String order) {
        Sort.Direction direction = "desc".equals(order) ? Sort.Direction.DESC : Sort.Direction.ASC;
        // The id keeps namesakes in a stable order between pages.
        Sort byFullName = Sort.by("surname", "name", "id");
        if ("birth_date".equals(field)) {
            // People without a birth date come last in both directions.
            return Sort.by(new Sort.Order(direction, "birthDate").nullsLast()).and(byFullName);
        }
        return Sort.by(direction, "surname", "name").and(Sort.by("id"));
    }
}
