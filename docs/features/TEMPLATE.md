# Feature implementation template

This is the standard template for turning a `docs/features/<domain>/<feature>.md` spec into
code. Every file under `docs/features/` is currently an empty stub naming a planned feature —
use this doc two ways:

1. **Writing a spec** — fill a stub using the "Spec fields" section below before implementation
   starts.
2. **Implementing a spec** — follow the "Implementation checklist" section, which maps directly
   onto this repo's layered architecture (see root `CLAUDE.md`).

Domains map to Postgres schemas: `iam`, `people` and `employment` (existing), `blog`, `content` (planned). Each domain
gets its own schema, repositories, services, controllers, and permission namespace — never use
another domain's repositories directly; go through the service layer.

Schema/table changes are managed with Flyway (SQL migrations under
`server/src/main/resources/db/migration/`) — see the DB step below. This supersedes the older pattern of adding
numbered SQL files under `docker/initdb/`; those files are now frozen as the baseline schema for
a fresh database.

---

## Spec fields

Fill these in for a feature before writing code. Keep it short — this is a working note, not a PRD.

- **Summary** — one sentence: what the feature does and for whom.
- **Actors / permissions** — which `Permissions` constant(s) gate this (e.g. `blog:write`). Say
  if it's a new permission or reuses an existing one. Note if it's self-service (acting on your
  own record, e.g. "my profile") vs. management (acting on any record, needs elevated permission).
- **API contract** — method, path (`/api/v1/...`), request body/query shape, response shape,
  expected error cases (400/401/403/404/409) and the message for each.
- **Data model** — new/changed tables or columns, in the target schema. Note constraints,
  foreign keys, indexes.
- **Business rules** — validation rules beyond type-checking (uniqueness, state transitions,
  ownership checks), anything that isn't obvious from the DB schema.
- **UI** — page or component, where it's mounted/routed, states to handle (loading/empty/error),
  and the Ukrainian copy for labels/messages.
- **Out of scope** — explicitly note what this feature does *not* cover, if adjacent features
  exist (e.g. `topic-create` is out of scope for `post-crate`).

---

## Implementation checklist — server (`cd server`)

Work through the layers (`controller → service → repository → db`). All classes of a feature live
together in `com.cs7.hcm.<domain>.<feature>`; `iam/account` is the reference.

1. **DB** — if the feature needs new tables/columns, run `.\migrate.ps1 create <descriptive_name>`
   and write the SQL in the generated file. The server applies it on its next start. Flyway
   migrations only go forward and must not be edited once applied: undo a change with a new
   migration. Never add or edit files under `docker/initdb/` — they are frozen as the baseline
   schema for a fresh database. (The historical `init-db` stub features — `blog/init-db.md`,
   `content/init-db.md` — predate this convention.)
2. **Entity and repository** (`Foo`, `FooRepository`) — a JPA entity mapped to the table and a
   Spring Data interface with derived or `@Query` methods. No business logic. See
   `AccountRepository` for list+search and `RoleRepository` for link tables.
3. **Service** (`FooService`) — `@Transactional`; business logic and `AppException` throws for
   expected failures (not-found, conflict, invalid state transition) live here, not in the
   controller.
4. **Requests and responses** (`FooRequests`, `FooResponses`) — records for the JSON bodies, with
   Bean Validation annotations and Ukrainian messages on the requests.
5. **Controller** (`FooController`) — one method per route: `@Valid @RequestBody`, call the
   service, return its result. Errors are turned into JSON by `GlobalExceptionHandler`.
6. **Permissions** — add any new permission to `config/Permissions` (`domain:action` naming, e.g.
   `BLOG_WRITE = "blog:write"`) and a rule for the new paths to `config/SecurityConfig`. Without a
   rule, a route is closed to everyone. Use `authenticated()` only for self-service endpoints like
   "my profile", which take `@CurrentUserId`. New permissions also need a row in `iam.permission`,
   given to the Admin role, so that it can be granted to others. If a permission may be limited to the
   person's own records, add it to `Permissions.SCOPED` and filter by scope in the query.
7. **Logging** — log anything worth an audit trail (creates, deletes, permission-sensitive
   actions) with SLF4J structured fields. Don't log routine reads.
8. **Tests** — `FooServiceTest` (Mockito, mocked repositories) and `FooControllerTest`
   (`@WebMvcTest`, extends `ApiTest`). Cover the happy path, the validation failure path, 401/403,
   and each `AppException` branch.

## Implementation checklist — client (`cd client`)

1. **Page/component** (`src/pages/<Feature>.tsx` for a routed page, `src/components/` for a
   reusable piece) — MUI components, all user-facing text in Ukrainian.
2. **Data fetching** — use `apiFetch` from `lib/api.ts` (handles auth header + refresh-on-401).
   Don't call `fetch` directly for authenticated endpoints.
3. **States** — handle loading (`CircularProgress`), empty, and error (`Alert severity="error"`)
   states explicitly; see `Accounts.tsx` for the reference shape (debounced search, paginated
   table, `TablePagination` with Ukrainian labels).
4. **Forms** (create/edit-style features) — client-side validation should mirror the server's
   validation constraints closely enough that users get inline feedback, but the server remains
   the source of truth — always handle the server's 400/409 response and surface its message.
5. **Routing/nav** — wire the page into whatever routes/nav exist at the time (check `App.tsx`
   and `TopBar.tsx`); gate nav entries by the permissions the logged-in user actually has, not
   just by hiding-and-hoping (the server enforces it either way).
6. **Tests** — colocate `*.test.tsx`. Use `@testing-library/react` + `user-event`, query by role
   with an accessible name. Stub `apiFetch`/`fetch` rather than hitting a real server.

## Definition of done

- [ ] Spec fields above are filled in (or the feature is trivial enough that the PR description
      covers them).
- [ ] All server layers present for any new endpoint; no logic skipped a layer.
- [ ] New permissions registered in `Permissions`, enforced in `SecurityConfig` **and** seeded/assignable.
- [ ] `@Valid` request record on every mutating endpoint.
- [ ] Tests added for server and client, `.\test-all.ps1` green.
- [ ] `npm run build` (client) and `./gradlew bootJar` (server) both pass.
- [ ] `npm run lint` clean on the client.
- [ ] All UI copy is Ukrainian.
- [ ] Manually exercised the happy path and at least one error path in the browser.

---

## Feature-shape variants

Most stubs in `docs/features/` fall into one of these shapes. Use the matching pattern instead
of designing from scratch each time.

| Shape | Examples | Pattern |
|---|---|---|
| **List** | `post-list`, `topic-list` | Paginated `GET` with optional `search`; mirror `AccountController.list` / `AccountService.list` (page/limit/search query params, `{ data, total, page, limit }` response) and `Accounts.tsx` (debounced search + `TablePagination`). |
| **Create** | `post-crate`, `topic-create`, `account-mngmt-create` | `POST`, `@Valid` request record, service checks uniqueness/business rules and throws `AppException(CONFLICT, ...)`, returns the saved record. |
| **Edit** | `post-edit`, `account-mngmt-edit`, `account-edit-my-profile` | `PATCH`/`PUT` by id (or by `@CurrentUserId` for the "my profile" self-service variant — no id in the URL, no elevated permission, service scopes the update to the caller). |
| **Status toggle** | `topic-deactivate`, `account-mngmt-deactivate` | `PATCH` on a sub-resource/status field rather than a full edit (e.g. `/topics/:id/deactivate`); the service changes only that field; `@DynamicUpdate` on the entity avoids a full-row overwrite. |
| **Change password** | `account-change-my-password`, `account-mngmt-change-password` | Self-service variant requires current password re-verification (compare against `password_hash` via `SignService.comparePassword`); management variant (admin resetting someone else's password) skips that check but requires the elevated permission. |
| **View profile** | `account-view-my-profile` | `GET` scoped to `@CurrentUserId`, no id param, no elevated permission. |
| **File upload** | `image-upload`, `document-upload`, `video-upload` | Take a `MultipartFile` in the controller and set `spring.servlet.multipart` limits; validate mime-type/size before hitting the service; decide and document storage location (filesystem path vs. object storage) in the spec's Data model section before implementing — this is the one shape not yet covered by an existing pattern in this repo, so pin it down first. |
| **Init DB** | `blog/init-db`, `content/init-db` | Historical shape — these two predate the migrations convention and describe schema (+ seed) SQL added directly under `docker/initdb/`. A new schema-only feature today is just a migration (see the DB step above); it doesn't need its own stub unless there's non-obvious seed data or permission wiring worth documenting. |

When a stub doesn't fit any row above, add the shape here once you've built it, so the next
similar feature doesn't start from zero.
