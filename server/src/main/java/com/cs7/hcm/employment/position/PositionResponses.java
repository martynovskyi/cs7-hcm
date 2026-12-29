package com.cs7.hcm.employment.position;

import com.cs7.hcm.shared.ActiveStatus;

/** JSON bodies returned by the positions API. */
public final class PositionResponses {

    private PositionResponses() {}

    public record Summary(int id, String name, ActiveStatus status) {
        public static Summary of(Position t) {
            return new Summary(t.getId(), t.getName(), t.getStatus());
        }
    }
}
