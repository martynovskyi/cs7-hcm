package com.cs7.hcm.employment.employment;

import com.fasterxml.jackson.annotation.JsonProperty;

/** JSON bodies returned by the departments API. */
final class DepartmentResponses {

    private DepartmentResponses() {}

    record Summary(
            int id, String name, @JsonProperty("short_name") String shortName, ActiveStatus status) {
        static Summary of(Department t) {
            return new Summary(t.getId(), t.getName(), t.getShortName(), t.getStatus());
        }
    }
}
