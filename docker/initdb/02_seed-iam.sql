-- '!' is not a valid hash, so nobody can sign in until the server replaces it on first start
-- (InitialPasswordSetup) and prints the generated password in its log.
INSERT INTO iam.account (login, password_hash, name, created_by, updated_by)
VALUES ('master', '!', 'Master', 1000, 1000)
ON CONFLICT (login) DO NOTHING;

DO $$
DECLARE
  v_creator    INTEGER;
  v_role_id    INTEGER;
  read_role_id INTEGER;
BEGIN
  SELECT id INTO STRICT v_creator FROM iam.account ORDER BY id LIMIT 1;

  INSERT INTO iam.permission (name, created_by)
    VALUES
      ('account:read', v_creator), ('account:create', v_creator), ('account:update', v_creator),
      ('role:read', v_creator), ('role:create', v_creator), ('role:update', v_creator), ('role:delete', v_creator)
    ON CONFLICT (name) DO NOTHING;

  INSERT INTO iam.role (name, created_by)
    VALUES ('Admin', v_creator)
    ON CONFLICT (name) DO NOTHING;
  
  INSERT INTO iam.role (name, created_by)
    VALUES ('ReadOnly', v_creator)
    ON CONFLICT (name) DO NOTHING;

  SELECT id INTO v_role_id    FROM iam.role       WHERE name = 'Admin';
  SELECT id INTO read_role_id FROM iam.role       WHERE name = 'ReadOnly';

  -- Admin must hold every permission: nobody can grant one they do not have themselves.
  INSERT INTO iam.role_permission (role_id, permission_id, scope, created_by)
    SELECT v_role_id, id, 'all', v_creator FROM iam.permission
    ON CONFLICT DO NOTHING;

  INSERT INTO iam.role_permission (role_id, permission_id, scope, created_by)
    SELECT read_role_id, id, 'all', v_creator FROM iam.permission WHERE name IN ('account:read', 'role:read')
    ON CONFLICT DO NOTHING; 

  INSERT INTO iam.account_role (account_id, role_id, created_by)
    VALUES (v_creator, v_role_id, v_creator)
    ON CONFLICT DO NOTHING;
END $$;
