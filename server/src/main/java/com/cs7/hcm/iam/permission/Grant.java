package com.cs7.hcm.iam.permission;

import com.cs7.hcm.shared.Scope;
import java.util.Collection;
import java.util.List;

/** A permission together with whose records it covers. */
public record Grant(String permission, Scope scope) {

    /**
     * The name checked in SecurityConfig: the bare permission only for the full scope, otherwise e.g.
     * {@code person:read:own}. A route that does not mention the narrow form therefore rejects it.
     */
    public String authority() {
        return scope == Scope.ALL ? permission : permission + ":" + scope.value();
    }

    public boolean covers(Grant other) {
        return permission.equals(other.permission) && scope.compareTo(other.scope) >= 0;
    }

    /** Drops grants that a wider one makes redundant, e.g. when several roles give the same permission. */
    static List<Grant> widest(Collection<Grant> grants) {
        return grants.stream()
                .distinct()
                .filter(g -> grants.stream().noneMatch(other -> !other.equals(g) && other.covers(g)))
                .toList();
    }
}
