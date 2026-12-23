## Spec

### Summary
List and search account records as account manager

### Actors / permissions
- Any user with `account:read` permission can call API
- `Користувачі` section in Settings is shown only to users with `account:read` permission

### API contract
GET `/api/v1/accounts`
Auth mandatory

#### Query params
- `page` - optional, default `1`, coerced to minimum `1`
- `limit` - optional, default `20`, clamped between `1` and `100`
- `search` - optional, trimmed; matches against `login`, `name`, `surname`

#### Responses
- `200` - returns a page of accounts: `{ data: Account[], total, page, limit }`, where `Account` is (`id`, `login`, `name`, `surname`, `email`, `status`) — excludes `password_hash`
- `401` - caller is unauthorized
- `403` - caller does not have permission
- `500` - server failed to handle request

### Data model
- `data` - array of accounts ordered by `id` ascending, page-sliced via `LIMIT`/`OFFSET`
- `total` - total row count matching the (optional) search filter, used for pagination
- `page`, `limit` - echoed back from the resolved request params

### Business rules
- `search`, when provided, matches accounts where `login`, `name`, or `surname` `ILIKE '%search%'` (case-insensitive substring, any of the three fields)
- `total` reflects the filtered count when `search` is set, otherwise the full account count
- invalid/missing `page` or `limit` fall back to defaults rather than erroring

### UI
- Settings (gear button in the top bar) → `Керування доступом` → `Користувачі` navigates to the accounts list page, updating the browser path to `/settings/iam/accounts` (back/forward and a direct/refreshed load of `/settings/iam/accounts` all resolve to the page)
- Search field above the table filters by login, name, or surname; input is debounced 300ms and resets to page 1 on change
- Table columns: `ID`, `Логін`,`Email`, `Ім'я`, `Прізвище`, `Статус` 
- Pagination control below the table with rows-per-page options `10`/`20`/`50`
- Loading spinner shown in place of rows while a page is fetching
- Fetch failure shows an error alert above the table

### Out of scope
- viewing a single account's detail (beyond what the list row shows)
- sorting other than by `id`
