-- '!' is not a valid hash, so nobody can sign in until the server replaces it on first start
-- (InitialPasswordSetup) and prints the generated password in its log.
INSERT INTO iam.account (login, password_hash, name, created_by, updated_by)
VALUES ('master', '!', 'Master', 1000, 1000)
ON CONFLICT (login) DO NOTHING;
