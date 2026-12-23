package com.cs7.hcm.shared;

/**
 * Paging and search parameters of a list request. Bad values fall back to the default instead of
 * failing the request.
 *
 * @param page 1-based
 * @param search null when there is nothing to search for
 */
public record PageQuery(int page, int limit, String search) {

    private static final int DEFAULT_LIMIT = 20;
    private static final int MAX_LIMIT = 100;

    public static PageQuery of(String page, String limit, String search) {
        return new PageQuery(
                Math.max(1, parseOr(page, 1)),
                Math.clamp(parseOr(limit, DEFAULT_LIMIT), 1, MAX_LIMIT),
                search == null || search.isBlank() ? null : search.strip());
    }

    private static int parseOr(String value, int fallback) {
        try {
            int parsed = value == null ? 0 : Integer.parseInt(value.strip());
            return parsed == 0 ? fallback : parsed;
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
