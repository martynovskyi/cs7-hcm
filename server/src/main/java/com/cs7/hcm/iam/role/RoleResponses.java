package com.cs7.hcm.iam.role;

import com.cs7.hcm.iam.permission.Grant;
import com.cs7.hcm.shared.Scope;
import com.cs7.hcm.shared.UtcTime;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;
import java.util.List;

/** JSON bodies returned by the roles API. */
final class RoleResponses {

    private RoleResponses() {}

    record Detail(
            int id,
            String name,
            @JsonProperty("created_at") @JsonFormat(pattern = UtcTime.JSON_PATTERN) LocalDateTime createdAt,
            @JsonProperty("created_by") int createdBy,
            List<RolePermission> permissions) {
        static Detail of(Role role, List<Grant> grants) {
            return new Detail(
                    role.getId(), role.getName(), role.getCreatedAt(), role.getCreatedBy(),
                    grants.stream().map(g -> new RolePermission(g.permission(), g.scope())).toList());
        }
    }

    record RolePermission(String name, Scope scope) {}
}
