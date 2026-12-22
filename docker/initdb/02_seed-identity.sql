-- '!' is not a valid hash, so nobody can sign in until the server replaces it on first start
-- (InitialPasswordSetup) and prints the generated password in its log.
INSERT INTO identity.account (login, password_hash, name, created_by, updated_by)
VALUES ('master', '!', 'Master', 1000, 1000)
ON CONFLICT (login) DO NOTHING;

DO $$
DECLARE
  v_creator    INTEGER;
  v_role_id    INTEGER;
  read_role_id INTEGER;
  v_perm_read  INTEGER;
  v_perm_write INTEGER;
BEGIN
  SELECT id INTO STRICT v_creator FROM identity.account ORDER BY id LIMIT 1;

  INSERT INTO identity.permission (name, created_by)
    VALUES ('identity:read',  v_creator)
    ON CONFLICT (name) DO NOTHING;

  INSERT INTO identity.permission (name, created_by)
    VALUES ('identity:write', v_creator)
    ON CONFLICT (name) DO NOTHING;

  INSERT INTO identity.role (name, created_by)
    VALUES ('Admin', v_creator)
    ON CONFLICT (name) DO NOTHING;
  
  INSERT INTO identity.role (name, created_by)
    VALUES ('ReadOnly', v_creator)
    ON CONFLICT (name) DO NOTHING;

  SELECT id INTO v_role_id    FROM identity.role       WHERE name = 'Admin';
  SELECT id INTO read_role_id FROM identity.role       WHERE name = 'ReadOnly';
  SELECT id INTO v_perm_read  FROM identity.permission WHERE name = 'identity:read';
  SELECT id INTO v_perm_write FROM identity.permission WHERE name = 'identity:write';

  INSERT INTO identity.role_permission (role_id, permission_id, created_by)
    VALUES (v_role_id, v_perm_read,  v_creator)
    ON CONFLICT DO NOTHING;

  INSERT INTO identity.role_permission (role_id, permission_id, created_by)
    VALUES (v_role_id, v_perm_write, v_creator)
    ON CONFLICT DO NOTHING;

  INSERT INTO identity.role_permission (role_id, permission_id, created_by)
    VALUES (read_role_id, v_perm_read, v_creator)
    ON CONFLICT DO NOTHING; 

  INSERT INTO identity.account_role (account_id, role_id, created_by)
    VALUES (v_creator, v_role_id, v_creator)
    ON CONFLICT DO NOTHING;
END $$;
