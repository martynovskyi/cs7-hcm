# CS7 HCM

Internal web service for document management.

## DB Init

`docker compose up -d postgres` runs the scripts in `docker/initdb/` on first start: the `identity` schema plus a `master` account (Admin role). Its default password is stored only as a bcrypt hash in `02_seed-identity.sql`; change it after the first login.

Later schema changes are Flyway scripts in `server/src/main/resources/db/migration`; the server applies pending ones when it starts. Create one with `.\migrate.ps1 create <name>`.

## Development

`mise install` provides Node 26 and JDK 25. Run `.\gradlew.bat bootRun` in `server/` (port 5000) and `npm run dev` in `client/` (port 4200).

## Release

```powershell
./scripts/release.ps1 0.2.0
```

Bumps `version.json`, runs lint and tests, then commits, tags `v0.2.0` and pushes. The tag starts `.github/workflows/release.yml`, which reruns CI, publishes the Docker image to GHCR and creates a GitHub release:

```bash
docker pull ghcr.io/martynovskyi/cs7-hcm:latest   # or :0.2 / :0.2.0
```
