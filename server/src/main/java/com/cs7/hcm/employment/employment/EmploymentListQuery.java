package com.cs7.hcm.employment.employment;

import com.cs7.hcm.shared.PageQuery;
import java.util.Set;
import org.springframework.data.domain.Sort;

/**
 * Parameters of the employments list. Unknown values fall back to the default.
 *
 * @param status {@code current}, {@code upcoming}, {@code ended} or {@code all}
 */
record EmploymentListQuery(PageQuery page, String status, Sort sort) {

    static final String ALL = "all";
    private static final Set<String> STATUSES = Set.of("current", "upcoming", "ended");

    /**
     * @param field {@code full_name} (default), {@code position} (the main one), {@code start_date} or {@code end_date}
     * @param order {@code asc} (default) or {@code desc}
     */
    static EmploymentListQuery of(PageQuery page, String status, String field, String order) {
        return new EmploymentListQuery(
                page, status != null && STATUSES.contains(status) ? status : ALL, sort(field, order));
    }

    private static Sort sort(String field, String order) {
        Sort.Direction direction = "desc".equals(order) ? Sort.Direction.DESC : Sort.Direction.ASC;
        // The id keeps equal rows in a stable order between pages.
        Sort byFullName = Sort.by("person.surname", "person.name", "id");
        return switch (field == null ? "" : field) {
            case "position" -> Sort.by(direction, "mainPosition").and(byFullName);
            // Employments without the date come last in both directions.
            case "start_date" -> Sort.by(new Sort.Order(direction, "startDate").nullsLast()).and(byFullName);
            case "end_date" -> Sort.by(new Sort.Order(direction, "endDate").nullsLast()).and(byFullName);
            default -> Sort.by(direction, "person.surname", "person.name").and(Sort.by("id"));
        };
    }
}
