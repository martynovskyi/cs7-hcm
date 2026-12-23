## Spec fields

### Summary
Reset any account's password as account manager — no current-password check, gated purely by permission.

### Actors / permissions
- Any user with `account:update` permission can call API
- Management variant: acts on an arbitrary account by `id`, not the caller's own record — see
  `account-change-my-password` for the self-service variant, which requires current-password
  re-verification instead of a permission check

### API contract
PATCH `/api/v1/accounts/:id/password`
Auth mandatory

#### Body
- `password` — the new password

#### Responses
- `204` - password updated, no body
- `400` - validation not passed
- `401` - caller is unauthorized
- `403` - caller does not have permission
- `404` - account with given `id` does not exist
- `500` - server failed to handle request

### Data model
- `password` - mandatory, length: 8-64, complexity: letter and a digit are required (same rule as `account-mngmt-create`)
- No new tables/columns; writes `iam.account.password_hash` and `updated_by`/`updated_at`
- No new refresh-token table — adds a `DELETE ... WHERE user_id = $1` query to `RefreshToken.dto.ts` (currently only keyed by `token`) to revoke all of that account's sessions

### Business rules
- validate data model
- account must exist, otherwise `404`
- caller must have every permission, with at least the same scope, that the target account has, otherwise `403` — so a manager cannot take over a stronger account
- identify caller and set `updated_by`
- new password is hashed with the existing bcrypt implementation (`SignService.hashPassword`, same path `AccountService.create` uses)
- no current-password check — that's what distinguishes this from the self-service variant
- revoke all of the target account's refresh tokens on success, forcing re-login everywhere (mirrors why `AuthService.logout` revokes on password-adjacent actions)
- does not change `status`; a `new` or `disabled` account keeps its status after the reset

### UI
- Add a "Скинути пароль" (reset password) action, icon `LockResetIcon` or similar, to the actions bar on the account detail page (`AccountDetail.tsx`, alongside `Редагувати` / `Заблокувати`), enabled only when `id != null` (never shown on `/me`) and gated by `account:update`
- Clicking opens a popup with a single password input (+ confirm-password input, client-side match check) and the same complexity hint text as the create popup
- On success, close the popup and show a brief confirmation (snackbar/alert); no page data changes since the response has no body
- On `400`/`404`, surface the server's message in the popup the same way the create/edit popups do

### Out of scope
- self-service password change (current-password re-verification, own account only) — covered by `account-change-my-password`
- forcing a password reset on next login / temporary passwords
- notifying the account owner (e.g. email) that their password was reset
