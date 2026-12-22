## Spec

### Summary
View the logged-in user's own account detail ("my profile"), self-service — no id param, no elevated permission.

### Actors / permissions
- Any authenticated account — `requireAuth` only, no `identity:*` permission check
- Self-service: the account is resolved from the JWT (`req.userId`), never from a client-supplied id
- `Мій профіль` menu item under the account menu in the top bar is available to any authenticated user (unlike `Користувачі`, which is disabled without `identity:read`)

### API contract
GET `/api/v1/accounts/me`
Auth mandatory

#### Responses
- `200` - returns the caller's own account detail: (`id`, `login`, `name`, `surname`, `email`, `status`, `created_at`, `created_by`, `updated_at`, `updated_by`, `roles`), same shape as `account-mngmt-view-account`'s `AccountDetailWithRoles` — excludes `password_hash`
- `401` - caller is unauthorized
- `500` - server failed to handle request

No `403`/`404`: a valid access token already implies the account exists (issued for a real account id); no permission gate beyond authentication.

### Data model
- No new tables/columns
- No new DTO query — reuses `AccountsDto.findById` (already returns the full row, no `password_hash`) and `RoleDto.listByAccount`, the same pair `account-mngmt-view-account`'s `AccountService.findById` already composes

### Business rules
- account id comes from `req.userId` (set by `requireAuth` from the JWT `sub` claim), never from the URL or body
- reuses `AccountService.findById(id)` as-is — the self-service guarantee comes entirely from the router passing `req.userId!` instead of a route param, not from new service logic
- response never includes `password_hash`

### UI
- `Мій профіль` menu item in the top bar's account menu (`TopBar.tsx`, in the existing `Menu` next to `Змінити пароль` / `Редагувати профіль`, above the `Divider`), enabled for every authenticated user
- Clicking it navigates to `/me`, pushing history state (back/forward and a direct/refreshed load of `/me` all resolve to the page)
- Page reuses the `AccountDetail.tsx` layout/component (`ID`, `Логін`, `Email`, `Ім'я`, `Прізвище`, `Статус` chip, `Створено`/`Ким`, `Оновлено`/`Ким`, `Ролі` chips) fetching `/api/v1/accounts/me` instead of `/api/v1/accounts/:id`
- `Назад` breadcrumb/button is omitted (or returns `home`) since this page isn't reached from the accounts list
- Actions bar entry points differ from the management view: `Редагувати` opens the `account-edit-my-profile` flow (self-service edit, not `account-mngmt-edit`); no activate/deactivate button (that's a management-only action, not available on your own record)
- Loading spinner while fetching; fetch failure shows an error alert

### Out of scope
- editing the profile — covered by `account-edit-my-profile`; this spec only adds the button that opens it
- changing password — covered by `account-change-my-password`; already stubbed as a menu item, unwired
- viewing/managing any other account — covered by `account-mngmt-view-account`
- role assignment display beyond the read-only chip list already shown by the reused layout
