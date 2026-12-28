package com.cs7.hcm.config;

import com.cs7.hcm.shared.Scope;
import java.util.List;
import java.util.Set;

/**
 * Permission names ({@code <area>:<operation>}, see docs/permissions.md), as checked in SecurityConfig. Each one also needs a row in iam.permission so
 * that roles can hold it, and must be given to the Admin role: nobody can grant what they lack.
 */
public final class Permissions {

    public static final String ACCOUNT_READ = "account:read";
    public static final String ACCOUNT_CREATE = "account:create";
    public static final String ACCOUNT_UPDATE = "account:update";
    public static final String ROLE_READ = "role:read";
    public static final String ROLE_CREATE = "role:create";
    public static final String ROLE_UPDATE = "role:update";
    public static final String ROLE_DELETE = "role:delete";
    public static final String PERSON_READ = "person:read";
    public static final String PERSON_CREATE = "person:create";
    public static final String PERSON_UPDATE = "person:update";
    public static final String PERSON_DELETE = "person:delete";
    public static final String EMPLOYMENT_READ = "employment:read";
    public static final String EMPLOYMENT_CREATE = "employment:create";
    public static final String EMPLOYMENT_UPDATE = "employment:update";
    public static final String EMPLOYMENT_DELETE = "employment:delete";
    public static final String POSITION_READ = "position:read";
    public static final String POSITION_CREATE = "position:create";
    public static final String POSITION_UPDATE = "position:update";
    public static final String POSITION_DELETE = "position:delete";
    public static final String DEPARTMENT_READ = "department:read";
    public static final String DEPARTMENT_CREATE = "department:create";
    public static final String DEPARTMENT_UPDATE = "department:update";
    public static final String DEPARTMENT_DELETE = "department:delete";
    public static final String ABSENCE_READ = "absence:read";
    public static final String ABSENCE_CREATE = "absence:create";
    public static final String ABSENCE_UPDATE = "absence:update";
    public static final String ABSENCE_DELETE = "absence:delete";

    /** Permissions that may be limited to the person's own records. The rest are all or nothing. */
    private static final Set<String> SCOPED = Set.of();

    private Permissions() {}

    public static List<Scope> allowedScopes(String permission) {
        return SCOPED.contains(permission) ? List.of(Scope.OWN, Scope.ALL) : List.of(Scope.ALL);
    }
}
