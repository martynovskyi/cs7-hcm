package com.cs7.hcm.shared;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

/** created_at/updated_at are TIMESTAMP columns without a zone; they always hold UTC. */
public final class UtcTime {

    /** Same shape as JavaScript's Date.toISOString(). */
    public static final String JSON_PATTERN = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'";

    private UtcTime() {}

    public static LocalDateTime now() {
        return LocalDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
    }
}
