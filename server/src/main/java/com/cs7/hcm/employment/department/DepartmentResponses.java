package com.cs7.hcm.employment.department;

import com.cs7.hcm.shared.ActiveStatus;
import com.fasterxml.jackson.annotation.JsonProperty;

/** JSON bodies returned by the departments API. */
public final class DepartmentResponses {

    private DepartmentResponses() {}

    public record Summary(
            int id, String name, @JsonProperty("short_name") String shortName, ActiveStatus status) {
        public static Summary of(Department t) {
            return new Summary(t.getId(), t.getName(), t.getShortName(), t.getStatus());
        }
    }
}
