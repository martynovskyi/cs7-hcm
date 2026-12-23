## Spec fields

### Summary
Activate/block an existing account (toggle `status` between `active` and `disabled`) as account manager.

### Actors / permissions
- Any user with `account:update` permission can call API
- Reuses the `account:update` gate already used by `account-mngmt-edit`/`account-mngmt-change-password` — no new permission
- A manager cannot change the status of their own account (self-lockout guard), even though they hold `account:update`

### API contract
PATCH `/api/v1/accounts/:id/status`
Auth mandatory

#### Body
- `status` — `'active' | 'disabled'`

#### Responses
- `200` - status updated, returns `{ status: AccountStatus }`
- `400` - validation not passed (`status` missing or not one of `active`/`disabled`), or caller targets their own account
- `401` - caller is unauthorized
- `403` - caller does not have permission
- `404` - account with given `id` does not exist
- `500` - server failed to handle request

### Data model
- No new tables/columns; reuses the existing `iam.account.status` enum (`'new' | 'active' | 'disabled'`) and `AccountsDto.updateStatus` (currently only called internally by `AuthService.login` to flip `new` → `active` on first login)
- Writes `status`, `updated_by`, `updated_at` on `iam.account`
- No new refresh-token query; reuses `RefreshTokenService.revokeAllForAccount` (already added for `account-mngmt-change-password`)

### Business rules
- validate `status` is exactly `'active'` or `'disabled'` — `'new'` is not settable through this endpoint
- account must exist, otherwise `404`
- caller must have every permission, with at least the same scope, that the target account has, otherwise `403` — so a manager cannot take over a stronger account
- caller cannot target their own account id (`req.userId === id`), otherwise `400` — prevents an account manager from locking themselves out
- identify caller and set `updated_by`
- setting `status: 'disabled'` revokes all of the target account's refresh tokens (`RefreshTokenService.revokeAllForAccount`), forcing immediate logout everywhere, mirroring `account-mngmt-change-password`; a still-live access token stops working at once too, because the account status is checked on every request
- setting `status: 'active'` does not revoke sessions
- no-op is allowed: setting the account to the status it already has still updates `updated_by`/`updated_at`
- refresh the status chip on the account detail page after the change

### UI
- Wires up the existing disabled "Заблокувати"/"Активувати" toggle button on the account detail page (`AccountDetail.tsx`), which today renders with a "Функція ще не реалізована" tooltip and no handler — remove the tooltip/`disabled` and give it an `onClick`
- Button reads `account.status === 'disabled' ? 'Активувати' : 'Заблокувати'` (already implemented) and calls `PATCH /api/v1/accounts/:id/status` with the opposite status
- Gated by `account:update` (like the other action-bar buttons) and additionally disabled when `id === currentUserId` — decoding the caller's own account id requires extending `decodeToken` in `App.tsx` to also read the `id` claim already present in the access token payload, and passing it down to `AccountDetail`
- Clicking "Заблокувати" (active → disabled direction only) opens a confirmation dialog that explains the account will be logged out everywhere, and requires the manager to type the account's exact `login` into a text field to confirm; the "Заблокувати" submit button in the dialog stays disabled until the typed value matches, guarding against blocking the wrong account; clicking "Активувати" calls the API directly, no confirmation/typed input
- On success, update the status chip and action button label from the response, and show a brief confirmation (snackbar/alert), matching the pattern used by `account-mngmt-edit-roles`
- On `400`/`404`, surface the server's message via an alert the same way other action-bar flows do

### Out of scope
- setting status back to `new`
- self-service deactivation (a user disabling their own account) — blocked entirely, no such flow exists
- notifying the account owner (e.g. email) that their account was blocked/activated
- bulk activate/deactivate from the accounts list
- automatic deactivation (e.g. inactivity policies)
