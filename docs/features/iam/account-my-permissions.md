## Spec fields

### Summary
Tell the client what the signed-in account may do, so that it can enable or disable buttons and menu items.

### Actors / permissions
- Any signed-in account, for itself only

### API contract
GET `/api/v1/accounts/me/permissions`

#### Responses
- `200` - `{ permissions: string[] }`, e.g. `account:read`, or `person:read:own` for a narrow scope; empty while a one-time password must be changed
- `401` - caller is unauthorized

### Business rules
- the access token carries no roles or permissions, so its size does not depend on how many there are
- the server reads permissions from the database on every request and never relies on the client's copy

### UI
- loaded before the first signed-in page is shown and again after each token refresh
- if loading fails, the previously known permissions stay (none on first load)
