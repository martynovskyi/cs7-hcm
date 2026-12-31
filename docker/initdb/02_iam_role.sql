CREATE TABLE iam.role (
  id         SERIAL       PRIMARY KEY,
  name       VARCHAR(100) NOT NULL UNIQUE,
  created_at TIMESTAMP    NOT NULL DEFAULT NOW(),
  created_by INTEGER      NOT NULL REFERENCES iam.account(id)
);

CREATE TABLE iam.permission (
  id         SERIAL       PRIMARY KEY,
  name       VARCHAR(200) NOT NULL UNIQUE,
  created_at TIMESTAMP    NOT NULL DEFAULT NOW(),
  created_by INTEGER      NOT NULL REFERENCES iam.account(id)
);

CREATE TABLE iam.account_role (
  account_id INTEGER   NOT NULL REFERENCES iam.account(id) ON DELETE CASCADE,
  role_id    INTEGER   NOT NULL REFERENCES iam.role(id)    ON DELETE CASCADE,
  created_at TIMESTAMP NOT NULL DEFAULT NOW(),
  created_by INTEGER   NOT NULL REFERENCES iam.account(id),
  PRIMARY KEY (account_id, role_id)
);

CREATE TABLE iam.role_permission (
  role_id       INTEGER   NOT NULL REFERENCES iam.role(id)       ON DELETE CASCADE,
  permission_id INTEGER   NOT NULL REFERENCES iam.permission(id) ON DELETE CASCADE,
  -- Whose records the permission covers: the person's own or everyone's.
  scope         VARCHAR(20) NOT NULL CHECK (scope IN ('own', 'all')),
  created_at    TIMESTAMP NOT NULL DEFAULT NOW(),
  created_by    INTEGER   NOT NULL REFERENCES iam.account(id),
  PRIMARY KEY (role_id, permission_id)
);

CREATE INDEX ON iam.account_role (account_id);
CREATE INDEX ON iam.account_role (role_id);
CREATE INDEX ON iam.role_permission (role_id);
CREATE INDEX ON iam.role_permission (permission_id);
