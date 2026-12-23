## Spec fields

### Summary
View, create, edit and delete roles, and choose which permissions each one gives.

### Actors / permissions
- `role:read` — view roles and the list of permissions
- `role:create`, `role:update`, `role:delete` — create, edit and delete roles

### API contract
- GET `/api/v1/roles` — all roles (`id`, `name`, `created_at`, `created_by`)
- GET `/api/v1/roles/:id` — one role, plus `permissions: [{ name, scope }]`
- POST `/api/v1/roles` — `201`, returns the role
- PATCH `/api/v1/roles/:id` — `200`, returns the role
- DELETE `/api/v1/roles/:id` — `204`
- GET `/api/v1/permissions` — `[{ name, scopes }]`, where `scopes` lists the allowed ones

#### Body (`POST`, `PATCH`)
- `name` — 1-100 characters, unique
- `permissions` — `[{ name, scope }]`, the full wanted set (replaces the current one)

#### Error responses
- `400` - validation not passed, permission repeated, scope not allowed for it, or it is the caller's own role
- `401` / `403` - not signed in / no permission, or the role involves access the caller does not have
- `404` - role does not exist
- `409` - name is taken, or the role to delete is still assigned to an account

### Data model
- `iam.role_permission.scope` — `own` or `all`

### Business rules
- caller must have every permission, with at least the same scope, that the role gives before and after the change
- caller cannot change or delete a role assigned to them, so the last administrator cannot lock everyone out
- permissions are fixed in code (`config/Permissions`) and cannot be created through the API
- when several roles give the same permission, the widest scope wins

### UI
- Settings («Налаштування», gear button in the top bar) → «Керування доступом» → «Ролі» (`/settings/iam/roles`): a table of roles; each button is disabled without its permission
- The create/edit dialog has the name and a grid of checkboxes, with areas as rows and operations as columns. Choosing any operation also chooses `read`. A scope select appears only for permissions that allow more than one scope, and starts with the narrowest
- Deleting asks for confirmation

### Out of scope
- the `department` scope
- viewing a role's permissions in the UI without `role:update`
