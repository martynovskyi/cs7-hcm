## Spec fields

### Summary
Edit the logged-in user's own profile (`name`/`surname`/`email`), self-service — no `identity:write` permission needed, `login` and roles are untouched.

### Actors / permissions
- Any authenticated account — `requireAuth` only, no `identity:*` permission check
- Self-service: acts on the caller's own account, resolved from the JWT (`req.userId`), never a client-supplied `id` — see
  `account-mngmt-edit` for the management variant, which acts on an arbitrary account by `id` and is gated by
  `identity:write` instead

### API contract
PATCH `/api/v1/accounts/me`
Auth mandatory

#### Body
- `email`
- `name`
- `surname`

#### Responses
- `200` - account updated, returns the caller's updated account (`id`, `login`, `name`, `surname`, `email`, `created_at`) — same shape as `account-mngmt-edit`
- `400` - validation not passed
- `401` - caller is unauthorized
- `409` - email is already used by another account
- `500` - server failed to handle request

No `403`/`404`: a valid access token already implies the account exists; no permission gate beyond authentication.

### Data model
- Reuses `EditAccountBody` (`account.schemas.ts`) as-is — same fields/rules as `account-mngmt-edit`: `email` unique
  (excluding this account), valid email if passed; `name`/`surname` length 255 max
- No new tables/columns

### Business rules
- account id comes from `req.userId` (set by `requireAuth` from the JWT `sub` claim), never from the URL or body
- reuses `AccountService.update(id, input, updatedBy)` as-is, called with `id = updatedBy = req.userId!` — the
  self-service guarantee comes entirely from the router passing `req.userId!` instead of a route param, not from new
  service logic (mirrors `account-view-my-profile`)
- if `email` is unchanged for this account, skip the uniqueness check (existing `update` behavior)
- `login`, `status`, and roles are untouched by this endpoint

### UI
- Enable the "Редагувати" action button on `AccountDetail.tsx` when viewing `/me` (`id == null`) — currently rendered
  disabled with a "Функція ще не реалізована" tooltip; drop the tooltip/disabled state for this case (the permission
  gate stays as-is for the management case, `id != null`)
- Reuses `CreateAccountDialog` in edit mode, same as `account-mngmt-edit`; the dialog needs to know it's editing the
  caller's own account (a new `self` prop or equivalent) so it submits to PATCH `/api/v1/accounts/me` instead of
  PATCH `/api/v1/accounts/:id`
- Entry point is the existing "Редагувати" button on the `/me` page only (reached via "Мій профіль" in the top bar's
  account menu) — the separate "Редагувати профіль" menu item was removed rather than wired up, to avoid two paths to
  the same action
- Popup handles validation and error responses the same way as `account-mngmt-edit`
- On success, refresh the profile page's data (same `refetchKey` pattern already used for the management edit)

### Out of scope
- `login` changes — immutable via any edit endpoint
- password changes — covered by `account-change-my-password`
- role assignment changes
- activation/deactivation of your own account — no self-service equivalent to `account-mngmt-edit-status`
- editing another account's profile — covered by `account-mngmt-edit`
