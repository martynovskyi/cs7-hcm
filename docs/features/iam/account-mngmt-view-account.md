## Spec

### Summary
View a single account's full detail (as account manager)

### Actors / permissions
- Any user with `account:read` permission can call API
- Reuses the `account:read` gate already used by the accounts list — no new permission

### API contract
GET `/api/v1/accounts/:id`
Auth mandatory

#### Responses
- `200` - returns the account detail: (`id`, `login`, `name`, `surname`, `email`, `status`, `created_at`, `created_by`, `updated_at`, `updated_by`, `roles`), where `roles` is `string[]` of assigned role names and `created_by`/`updated_by` are account ids — excludes `password_hash`
- `401` - caller is unauthorized
- `403` - caller does not have permission
- `404` - account with given `id` does not exist
- `500` - server failed to handle request

### Data model
- No new tables/columns
- `AccountsDto` needs a `findById` query returning the full row (`id`, `login`, `name`, `surname`, `email`, `status`, `created_at`, `created_by`, `updated_at`, `updated_by`) — not currently exposed by any existing query (`list` omits timestamps/audit columns, `findByLogin`/`findByLoginWithHash` are keyed by login and used only by auth)
- Roles come from `RoleDto.listByAccount(accountId)` (already implemented, currently unused) — map to role names for the response

### Business rules
- account must exist, otherwise `404`
- response never includes `password_hash`

### UI
- Clicking a row in the accounts list (`Accounts.tsx`) navigates to `/settings/iam/accounts/:id`, pushing history state (back/forward and a direct/refreshed load of `/settings/iam/accounts/:id` all resolve to the page)
- Detail page shows: `ID`, `Логін`, `Email`, `Ім'я`, `Прізвище`, `Статус` (chip, same labels/colors as the list), `Створено` (`created_at`)/`Ким` (`created_by`), `Оновлено` (`updated_at`)/`Ким` (`updated_by`), and `Ролі` as a list of chips
- `Назад` link/button returns to the accounts list
- Loading spinner while fetching; fetch failure shows an error alert; a `404` shows "Обліковий запис не знайдено"
- Actions bar on the detail page with entry points into the existing edit/activate-deactivate flows (opens the edit popup from `account-mngmt-edit`, triggers the toggle from `account-mngmt-edit-status`) — this spec only wires the buttons, it doesn't own their behavior

### Out of scope
- editing the account itself (the popup's fields/validation/submit behavior) — covered by `account-mngmt-edit`; this spec only adds the button that opens it
- the activate/deactivate toggle behavior itself — covered by `account-mngmt-edit-status`; this spec only adds the button that triggers it
- password changes — covered by `account-mngmt-change-password`
- assigning/removing roles from this page (read-only display only)
