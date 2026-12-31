# CLAUDE.md

CS7 HCM — open-source, self-hosted web service for document management. Currently has the IAM (identity and access management) features (accounts, auth, roles, permissions), people (general data) and employment (positions, departments, periods of work, days off).

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Open-source rules

The code, git history, issues, CI logs and Docker images are to be treated as public, and strangers run the app on their own servers.

- **Nothing private in the repo**: no secrets, real personal data, customer names, or internal hostnames/IPs, including in tests, seeds, docs, screenshots and commit messages. Use made-up data and `example.com`. A secret that was ever committed must be replaced, not just deleted.
- **Secure by default**: a fresh install must be safe without reading the docs. Do not add shared default passwords or keys, and do not expose ports or endpoints more widely than needed. Never rely on attackers not knowing the code.
- **Nothing specific to one organization**: make such values settings with sensible defaults, and add new environment variables to `server/.env.example`.
- **Upgrades must work for others**: never edit a released migration; add a new one. Call out breaking changes to the API, settings or schema.
- **Dependencies and copied code**: check that the license allows redistribution and is compatible with the project's license (Apache-2.0); keep required notices. Ask before adding anything copyleft or without a license.
- **Security issues**: do not describe an unfixed vulnerability in public issues, PRs, commits, `TODO.md` or docs.
- **Docs for newcomers**: when setup, settings or behaviour change, update `README.md`/`docs/` in the same change, without assuming inside knowledge.

## Project structure

Monorepo with two independent workspaces — no root-level package.json. Each workspace manages its own dependencies and scripts:

- `client/` — Angular 22 + Angular Material + TypeScript frontend (standalone components, signals, zoneless)
- `server/` — Spring Boot 4 backend (Java 25, Gradle, Spring Data JPA, PostgreSQL)

## Commands

All commands must be run from within the respective workspace directory.

### Client (`cd client`)

```bash
npm run dev         # ng serve on :4200, proxies /api to :5000 (proxy.conf.json)
npm run build       # production build to client/dist (served by the server)
npm run build:stage # same, with the stage environment (page title "Stage CS7 HCM")
npm run lint        # angular-eslint (TS + template + template a11y rules)
npm test            # run Vitest suite once (Angular unit-test builder)
npm run test:watch  # run Vitest in watch mode
```

### Server (`cd server`)

Needs JDK 25 (`mise install`). On Windows use `.\gradlew.bat`.

```bash
./gradlew bootRun   # run on :5000 with the repo-root .env
./gradlew test      # run the JUnit suite
./gradlew bootJar   # build/libs/app.jar
```

In Git Bash, do not pipe `gradlew` output: the Gradle daemon keeps the pipe open and the command never returns. Redirect to a file instead.

## Architecture

**Client**: Angular CLI app (`@angular/build:application`, esbuild). Entry at `client/src/main.ts`, providers in `src/app/app.config.ts`, routes in `src/app/app.routes.ts` (lazy `loadComponent` per page). Signed-in pages are children of `layout/shell` (top bar + mobile drawer) behind `authGuard`; `/login` sits behind `guestGuard`. Areas with a side menu share `layout/section-area`, and their sections are listed in groups in `layout/sections.ts`: «Відділ кадрів» (`/hr`) has employees, positions, departments and reports, and settings (`/settings`) hold administration, including accounts and roles. To add a section, add it there plus a child route. Areas set `fullWidth: true` in the route data to get the whole screen; their menu collapses to icons. Route params bind to component inputs (`withComponentInputBinding`).

- **Auth**: `shared/auth.service.ts` keeps the JWT pair in localStorage and exposes `tokens`/`user`/`permissions` signals (check with `hasPermission`; permissions come from `GET /accounts/me/permissions`, loaded by `authGuard` and after each token refresh, never from the JWT); `shared/auth.interceptor.ts` adds the Bearer token to `/api/` calls and refreshes once on 401 (logs out if that fails). Use `HttpClient` — never raw `fetch`.
- **HTTP**: each feature has a `<feature>.service.ts` wrapping its endpoints; components load data with `rxResource` and turn errors into messages with `apiErrorMessage(err, fallback)` from `shared/api-error.ts`.
- **UI**: Angular Material (M3). Theme/brand colours live in `src/styles.scss` (`mat.theme` + `mat.theme-overrides` with `light-dark()` — follows the OS colour scheme). Icons are self-hosted Material Symbols (`<mat-icon>name</mat-icon>`). Form fields default to `outline`. Dates are entered with `<app-date-field>` (`shared/date-field.ts`), whose value is a `yyyy-MM-dd` string. Dialogs are opened with `MatDialog` using `FORM_DIALOG` from `shared/dialog.ts` and return their result through `dialogRef.close(value)`. No Material alert exists — use `shared/alert.ts`.
- **Screen sizes**: every page must work at 1024×768, 1366×768, 1920×1080 (Full HD) and on phones (from 360px wide): no horizontal page scrolling (a wide table may scroll inside its own panel), and nothing cut off or overlapping. Check all four when changing a layout. Below 900px the layout switches to the mobile one (drawer, stacked menus).
- **Components**: standalone, `ChangeDetectionStrategy.OnPush`, `input()`/`output()`/signals, built-in control flow (`@if`/`@for`). Reactive forms (`NonNullableFormBuilder`) for multi-field forms.
- **Build env**: `src/environments/environment.ts` (swapped for `environment.stage.ts` by the `stage` configuration). App version comes from the root `.version` (`shared/app-version.ts`).

**Server**: Spring Boot app, entry point `HcmApplication`, package root `com.cs7.hcm`. Settings are in `src/main/resources/application.yaml`, bound to `config/AppProperties`; values come from environment variables or the repo-root `.env` (`DATABASE_URL`, `JWT_SECRET`, `REFRESH_SECRET`, optional `PORT`, `LOG_LEVEL`, `CLIENT_DIST`, `TRUSTED_PROXIES`). It also serves the built client, falling back to `index.html` for non-`/api` paths. The `prod` profile switches logs to JSON.

**No shared code** between client and server — they are fully separate workspaces with no cross-imports. (Each workspace has its own internal `shared/`, described below — that's intra-workspace only.)

### Feature-based folders

Both workspaces group code by domain feature rather than by technical layer:

- `server/src/main/java/com/cs7/hcm/<domain>/<feature>/` — e.g. `iam/account/` holds `AccountController`, `AccountService`, `AccountRepository`, the `Account` entity, and the `AccountRequests`/`AccountResponses` JSON records together, flat, no layer subfolders. Tests mirror the package under `src/test/java`. Package names are single lowercase words; a feature that would need several belongs inside an existing one (the people import is in `people/person/`). The `employment` domain has the features `employment` (`Employment`, `EmploymentPosition`, `Period`), `position`, `department`, `absence` (absences and vacation balances) and `report`; `position` and `department` must not depend on the others. Keep classes package-private unless another feature needs them.
- `client/src/app/features/<domain>/<feature>/` — e.g. `features/iam/account/` holds the feature's components (`accounts.ts` + `.html` + `.scss`), its `account.service.ts`, `account.types.ts`, and their `*.spec.ts` files. App chrome lives in `client/src/app/layout/`.
- `com.cs7.hcm.shared` and `client/src/app/shared/` — code used across multiple features within that workspace (e.g. `SignService`, `CsvTable` on the server; `shared/auth.service.ts`, `shared/alert.ts` on the client).
- Cross-cutting server infra lives in `config/` (security, database, JSON, static client) and `errors/` (`AppException`, `ErrorCode`, `GlobalExceptionHandler`).

The client has a `@/` path alias for `src/app/*`. Use `@/...` for imports that cross a feature boundary; use relative imports within the same feature folder.

### Server layer pattern

```
controller  →  service  →  repository  →  db
```

| Layer | Responsibility |
|---|---|
| **Controller** (`FooController`) | Map routes, validate the body (`@Valid`), call the service. No business logic. |
| **Service** (`FooService`) | Business logic. `@Transactional` on the class, `readOnly = true` on reads. Returns response records, not entities, where the entity holds anything private. |
| **Repository** (`FooRepository`) | Spring Data JPA interface. Database access only. |

- **Permissions** are declared per path in `config/SecurityConfig`, not with `@PreAuthorize`, so that 403 is decided before the body is validated. A new route is closed to everyone (403) until you add a rule there. `docs/permissions.md` defines the operations a permission can have. Permission names live in `config/Permissions`; each also needs a row in `iam.permission` and must be given to the Admin role. The access token only identifies the caller: account status and permissions are read from the database on every request (`shared/AccountAccess`).
- **Scope**: a role holds each permission with a scope (`own` or `all`, see `docs/glossary.md`). `all` gives the authority `person:read`, `own` gives `person:read:own`. Name the `:own` form in `SecurityConfig` only if the service filters by it in the query, and list the permission in `Permissions.SCOPED`.
- **No escalation**: anything that hands out access or takes over an account (roles, password reset, status) must call `GrantGuard`, which rejects access the caller does not have.
- `@CurrentUserId int userId` injects the caller's account id.
- JSON keeps the existing names: `created_at`-style for database fields (`@JsonProperty`), timestamps formatted with `UtcTime.JSON_PATTERN`.

### Error handling

Throw `AppException(HttpStatus, ErrorCode)` for expected errors; add new codes with their Ukrainian message to `ErrorCode`. `GlobalExceptionHandler` turns every exception into `{ "error": message }`; unexpected ones are logged and answered with a generic 500. Never build error responses in controllers.

### Payload validation

Request bodies are records in `<Feature>Requests` with Bean Validation annotations and Ukrainian messages. Normalise input (trim, `""` → `null`) in the record's compact constructor. The client is shown the first invalid field in record component order, so declare components in form order and let each field break only one rule at a time (see `@Password`).

### Logging

Use SLF4J with structured fields, never `System.out`. Do not log tokens, passwords or request headers (sole exception: the one-time password in `InitialPasswordSetup`).

```java
log.atInfo().addKeyValue("accountId", id).log("Account password changed by owner");
log.error("Something failed", ex);
```

`RequestLoggingFilter` logs every request. The level comes from `LOG_LEVEL` (default `info`).

### Database

- `docker/initdb/` creates the initial schema. Its files are named `<number>_<domain>_<area>[_<purpose>].sql`, e.g. `08_employment_department.sql` or `04_iam_role_seed.sql`, and run in number order; an area's permissions and grants are in its own file. Later changes are Flyway scripts in `src/main/resources/db/migration` (`.\migrate.ps1 create <name>`), applied when the server starts. Hibernate only validates the schema.
- Use derived queries or `@Query` with named parameters; never build SQL from user input.
- Link tables carry `created_by`, so they are written with native queries instead of `@ManyToMany`.
- `TIMESTAMP` columns hold UTC: use `UtcTime.now()`.

## Testing

The server uses **JUnit 5 + Mockito + AssertJ** (`FooServiceTest` in the same package under `src/test/java`); the client uses **Vitest**, with `*.spec.ts` files next to the code they cover (e.g. `accounts.ts` → `accounts.spec.ts`).

**Any new functionality (a new service method, controller action, validation rule, Angular component/service/guard/interceptor, or client util) must come with unit tests covering it — write them in the same change, not as a follow-up.** Bug fixes should add a regression test that fails without the fix. Skip tests only for trivial wiring (e.g. a router mount with no logic) or when the user explicitly says not to.

### Server (`server/src/test/java`)

- Never hit a real database. Services: plain Mockito with mocked repositories (see `AccountServiceTest`).
- Controllers: `@WebMvcTest(FooController.class)` extending `ApiTest`, with the service as `@MockitoBean`. Security, validation and JSON are real, so assert on status and body, and cover 401/403 for new routes (see `AccountControllerTest`).
- Repository queries are not covered by unit tests: run the server against the local Postgres after changing one.
- Test settings are in `src/test/resources/config/application.yaml`.

### Client (`client/src/**/*.spec.ts`)

- Runner: `ng test` (Angular `@angular/build:unit-test` builder → Vitest + jsdom, globals on). Config is in `angular.json` → `test.options`: `src/test/setup.ts` (jest-dom matchers, in-memory localStorage that is cleared after each test) and `src/test/providers.ts` (providers added to every TestBed, e.g. Material animations disabled). There is no `vitest.config.ts`.
- Render components with `@testing-library/angular` (`render(Component, { providers, inputs })`) + `@testing-library/user-event`; query by role/name the way a user would (`getByRole('button', { name: ... })`), not by CSS class or test id, unless there's no accessible alternative. Material icon ligatures are `aria-hidden`, so they don't pollute accessible names.
- HTTP: provide `provideHttpClient()` + `provideHttpClientTesting()` and answer requests via `HttpTestingController`. Data loaded through `rxResource` is requested after a change-detection pass, so use `await expectRequest(url)` from `src/test/helpers.ts` (it waits for the request), then `.flush(body)` / `.flush(...errorResponse(status, msg))`.
- Session: `signIn({ id, login })` from `src/test/helpers.ts` stores a fake JWT pair before rendering; pass `configureTestBed: withPermissions([...])` to `render` to give the user permissions.
- Dialogs: either render the dialog component directly with `dialogProviders(data)` (`features/iam/account/dialog-test-utils.ts`, mocks `MatDialogRef`) and assert on `dialogRef.close`, or drive the real `MatDialog` from the parent page (see `account-detail.spec.ts`).
- Services/interceptors/guards: plain `TestBed` (see `auth.interceptor.spec.ts`, `auth.guards.spec.ts`); routing end-to-end via `RouterTestingHarness` (`app.routes.spec.ts`).

## Terminology

Use the names in `docs/glossary.md` for code, database, API and UI text, and add new concepts there in the same change. In short: an **account** signs in, a **person** is who records are about, and employee/student are derived from a person's **relations** (`employment`, `enrollment`), never stored as a type.

## Language

All client-facing UI text must be written in Ukrainian.

## TypeScript

The client uses TypeScript 6 in strict mode with `module: preserve`, Angular `strictTemplates` and a `@/` path alias — see [Feature-based folders](#feature-based-folders).
