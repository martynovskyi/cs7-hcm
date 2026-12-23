## Spec fields

### Summary
Edit an existing account record as account manager

### Actors / permissions
- Any user with `account:update` permission can call API
- On UI controls Is disabled for non `account:update` permission

### API contract
PATCH `/api/v1/accounts/:id`
Auth mandatory

#### Body
- `email`
- `name`
- `surname`

#### Responses
- `200` - account updated, returns the updated account (`id`, `login`, `name`, `surname`, `email`, `created_at`)
- `400` - validation not passed
- `401` - caller is unauthorized
- `403` - caller does not have permission
- `404` - account with given `id` does not exist
- `409` - email is already used by another account
- `500` - server failed to handle request

### Data model
- `email` - unique (excluding this account), valid email if passed
- `name` - length: 255 max
- `surname` - length: 255 max

### Business rules
- validate data model
- account must exist, otherwise `404`
- identify caller and set `updated_by`
- if `email` is unchanged for this account, skip the uniqueness check
- refresh accounts list row after edit

### UI
- Add edit (pencil) action to each row of the accounts list table
- Add edit (pencil) action to actions bar on view account page
- Reuse the create popup screen in edit mode, pre-filled with the account's current values
- Popup handles validation and error responses the same way as create

### Out of scope
- `login` is immutable via this endpoint
- password changes — covered by `account-mngmt-change-password`
- role assignment changes
- activation/deactivation — covered by `account-mngmt-edit-status`
