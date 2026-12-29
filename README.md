# CS7 HCM

Open-source, self-hosted web service for document management.

## DB Init

`docker compose up -d postgres` runs the scripts in `docker/initdb/` on first start: the `iam` schema with a `master` account (Admin role), and the `people` and `employment` schemas. On its first start the server generates a random password for `master` and prints it once in its log (look for `one-time password`); you must change it at the first login.

A database created by an older version needs the scripts it is missing, once each and in this order, before the new server starts. Skip `03_people.sql` if the `people` schema already exists:

```bash
docker compose cp docker/initdb/03_people.sql postgres:/tmp/03_people.sql
docker compose exec postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /tmp/03_people.sql'

docker compose cp docker/initdb/04_employment.sql postgres:/tmp/04_employment.sql
docker compose exec postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /tmp/04_employment.sql'
docker compose cp docker/initdb/05_absence.sql postgres:/tmp/05_absence.sql
docker compose exec postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /tmp/05_absence.sql'
docker compose cp docker/initdb/06_person_contact.sql postgres:/tmp/06_person_contact.sql
docker compose exec postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /tmp/06_person_contact.sql'
```

If `employment.employment` still has the columns `start_date` and `end_date`, move them to the positions. Make a backup, stop the server and run this in `psql`:

```sql
BEGIN;
ALTER TABLE employment.employment_position
  ADD COLUMN start_date DATE,
  ADD COLUMN end_date DATE,
  ADD CONSTRAINT chk_employment_position_dates CHECK (end_date >= start_date),
  DROP CONSTRAINT uq_employment_position;
UPDATE employment.employment_position p SET start_date = e.start_date, end_date = e.end_date
  FROM employment.employment e WHERE e.id = p.employment_id;
ALTER TABLE employment.employment DROP COLUMN start_date, DROP COLUMN end_date;
CREATE INDEX ON employment.employment_position (employment_id);
COMMIT;
```

Later schema changes are Flyway scripts in `server/src/main/resources/db/migration`; the server applies pending ones when it starts. Create one with `.\migrate.ps1 create <name>`.

## Development

`mise install` provides Node 26 and JDK 25. Run `.\gradlew.bat bootRun` in `server/` (port 5000) and `npm run dev` in `client/` (port 4200).

To start over with an empty database, run `./scripts/reset-db.ps1` (PowerShell 7). It deletes all data in the local Postgres container after asking; add `-Backup` to save a dump to the temp folder first.

## Deployment

`docker compose up -d` needs a `.env` file next to `docker-compose.yml` with `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD`, `JWT_SECRET` and `REFRESH_SECRET` (two different random values of at least 32 characters, e.g. `openssl rand -hex 32`).

- **HTTPS**: the app itself speaks plain HTTP, so put a reverse proxy with HTTPS in front. Port 8080 listens on `127.0.0.1` only; set `APP_BIND` if the proxy runs on another host, and keep the port closed to everyone else.
- **`TRUSTED_PROXIES`**: a regular expression matching the IP addresses of your reverse proxies as the app sees them, e.g. `172[.]18[.]0[.]1`. `X-Forwarded-For` is ignored from any other address. Without it, all visitors appear to come from the proxy and share one login limit (100 failed attempts in 15 minutes). List every proxy in the chain, but never a range that also contains visitors. To find the address, look at `remoteAddress` in the request log.

## Terminology

[docs/glossary.md](docs/glossary.md) defines the terms used in the code and UI, such as account, person and employment.

## Contributing and security

See [CONTRIBUTING.md](CONTRIBUTING.md). Report vulnerabilities privately, as described in [SECURITY.md](SECURITY.md).

## Release

```powershell
./scripts/release.ps1 0.2.0
```

Bumps `version.json`, runs lint and tests, then commits, tags `v0.2.0` and pushes. The tag starts `.github/workflows/release.yml`, which reruns CI, publishes the Docker image to GHCR and creates a GitHub release:

```bash
docker pull ghcr.io/martynovskyi/cs7-hcm:latest   # or :0.2 / :0.2.0
```

## License

[Apache License 2.0](LICENSE)
