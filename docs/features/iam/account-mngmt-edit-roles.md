## Spec

### Summary
Assign/unassign roles on an existing account as account manager

### Actors / permissions
- Any user with `account:update` permission can call API; picking roles in the UI also needs `role:read`
- On UI, the roles edit action is disabled without both permissions and on the user's own account

### API contract
GET `/api/v1/roles`
Auth mandatory, requires `role:read`

PATCH `/api/v1/accounts/:id/roles`
Auth mandatory

#### Body (`PATCH .../roles`)
- `roleIds` — `number[]`, the full desired set of role ids for the account (replaces the current set, not a delta)

#### Responses (`GET /api/v1/roles`)
- `200` - returns all roles (`id`, `name`), used to populate the assignment picker
- `401` - caller is unauthorized
- `403` - caller does not have permission
- `500` - server failed to handle request

#### Responses (`PATCH .../roles`)
- `200` - roles updated, returns `{ roles: string[] }` — the account's current role names after the change
- `400` - validation not passed (`roleIds` missing/not an array, or contains a non-integer), or caller targets their own account
- `401` - caller is unauthorized
- `403` - caller does not have permission
- `404` - account with given `id` does not exist, or `roleIds` contains an id that doesn't exist
- `500` - server failed to handle request

### Data model
- No new tables/columns; uses existing `iam.account_role` join table
- `RoleDto.listByAccount` (current roles), `RoleDto.assignToAccount`, `RoleDto.unassignFromAccount` are already implemented and currently unused — this feature wires them up
- `RoleDto.list()` (already implemented, currently unused) backs the new `GET /api/v1/roles` endpoint

### Business rules
- validate `roleIds`: must be an array of integers (empty array is valid — clears all roles from the account)
- account must exist, otherwise `404`
- caller cannot change their own roles, otherwise `400` — also keeps the last administrator from locking everyone out
- caller must have every permission, with at least the same scope, that the account already has and that the newly added roles give, otherwise `403`
- every id in `roleIds` must reference an existing role, otherwise `404`
- diff the requested set against `RoleDto.listByAccount(id)`: call `assignToAccount` for ids newly present, `unassignFromAccount` for ids no longer present; unchanged ids are left untouched
- identify caller and pass as `createdBy` on newly assigned `account_role` rows
- the server applies role/permission changes at once (permissions are read from the database on every request); the affected user's UI catches up on the next token refresh — unlike `account-mngmt-change-password`, this does not revoke existing refresh tokens/sessions
- refresh the roles chips on the account detail page after save

### UI
- Add "Ролі" button in action bar on the account detail page (`AccountDetail.tsx`), gated by `account:update` and `role:read`, hidden/disabled when `id == null` (not shown on `/me`)
- Clicking opens a popup with a multi-select (checkbox list) of all roles from `GET /api/v1/roles`, pre-checked with the account's current roles
- Save calls `PATCH /api/v1/accounts/:id/roles` with the selected role ids; on success, close the popup, update the "Ролі" chips from the response, and show a brief confirmation (snackbar/alert), matching the pattern used by `account-mngmt-edit`
- On `400`/`404`, surface the server's message in the popup the same way the create/edit popups do
- No confirmation dialog on removing a role from the set — selection state in the popup is the single source of truth until "Save" is pressed

### Out of scope
- creating, renaming, or deleting roles themselves, and managing role→permission assignments — see `role-mngmt`
- self-service role changes (a user editing their own roles) — always account-manager driven, no `/me/roles` endpoint
- forcing re-login or revoking sessions when roles change
- audit/history log of role changes beyond `account_role.created_by`/`created_at`
