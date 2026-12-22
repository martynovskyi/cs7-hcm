## Spec fields

### Summary
Change the logged-in user's own password, self-service — requires re-entering the current password, no permission check.

### Actors / permissions
- Any authenticated account — `requireAuth` only, no `identity:*` permission check
- Self-service: acts on the caller's own account, resolved from the JWT (`req.userId`), never a client-supplied `id` — see
  `account-mngmt-change-password` for the management variant, which acts on an arbitrary account by `id` and is gated by
  `identity:write` instead of a current-password check

### API contract
PATCH `/api/v1/accounts/me/password`
Auth mandatory

#### Body
- `currentPassword` — the account's existing password
- `password` — the new password

#### Responses
- `204` - password updated, no body
- `400` - validation not passed, or `currentPassword` does not match the account's current password, or the new password equals the current one
- `401` - caller is unauthorized
- `500` - server failed to handle request

No `403`/`404`: a valid access token already implies the account exists; no permission gate beyond authentication.

### Data model
- `currentPassword` - mandatory, must match the caller's stored `password_hash`
- `password` - mandatory, length: 8-64, complexity: letter and a digit are required (same rule as `account-mngmt-change-password`/`account-mngmt-create`)
- No new tables/columns; writes `identity.account.password_hash` and `updated_by`/`updated_at`
- New DTO query `AccountsDto.findByIdWithHash` (mirrors the existing `findByLoginWithHash`, keyed by `id` instead of `login`) —
  `findById` intentionally excludes `password_hash`, so it can't be reused for verification here

### Business rules
- account id comes from `req.userId` (set by `requireAuth` from the JWT `sub` claim), never from the URL or body
- validate data model
- fetch the caller's account with hash and verify `currentPassword` against it via `SignService.comparePassword` (same check
  `AuthService.login` uses); on mismatch, `400`
- new password is hashed with `SignService.hashPassword`, same path `AccountService.create`/`AccountService.changePassword` uses
- identify caller and set `updated_by` to the same id being updated
- revoke all of the caller's refresh tokens on success (reuse `RefreshTokenService.revokeAllForAccount`), forcing re-login
  everywhere including the current session — mirrors `account-mngmt-change-password`
- does not change `status`
- clears `must_change_password`; while it is set (generated `master` password) the account has no permissions, and the UI shows this popup without a way to skip it, other than logging out

### UI
- Wire up the existing "Змінити пароль" menu item in the top bar's account menu (`TopBar.tsx`, currently a no-op `MenuItem`
  that only closes the menu), enabled for every authenticated user
- Clicking opens a popup with a current-password input, a new-password input, and a confirm-password input (client-side match
  check), plus the same complexity hint text as the create/reset popups
- On success, close the popup and log the user out immediately (call the existing `onLogout` flow / redirect to the login
  screen) rather than leaving a session whose refresh token was just revoked — show a one-time message explaining they need
  to log in again with the new password
- On `400`, surface the server's message in the popup the same way the create/reset popups do (distinct from the client-side
  "паролі не збігаються" mismatch message)

### Out of scope
- resetting another account's password without knowing the current one — covered by `account-mngmt-change-password`
- "forgot password" / email-based reset flow
- notifying the account owner (e.g. email) that their password was changed
