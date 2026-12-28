package com.cs7.hcm.employment.employment;

/** JSON bodies returned by the positions API. */
final class PositionResponses {

    private PositionResponses() {}

    record Summary(int id, String name, ActiveStatus status) {
        static Summary of(Position t) {
            return new Summary(t.getId(), t.getName(), t.getStatus());
        }
    }
}
