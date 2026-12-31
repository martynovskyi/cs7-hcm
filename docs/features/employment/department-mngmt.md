## Spec fields

### Summary
View, create, rename, deactivate and delete the departments that people work in.

### Actors / permissions
- `department:read` — open the page
- `department:create`, `department:update`, `department:delete` — create, change (also the status) and delete departments
- The list itself can also be read with `employment:read`, because hiring needs it
- Admin has all of them, ReadOnly has `department:read`

### API contract
- GET `/api/v1/departments` — all departments by name: `[{ id, name, short_name, status }]`
- POST `/api/v1/departments` — `201`, returns the department
- PATCH `/api/v1/departments/:id` — `200`, returns the department
- PATCH `/api/v1/departments/:id/status` — `{ status: "active" | "inactive" }`; `200`, returns the department
- DELETE `/api/v1/departments/:id` — `204`

#### Body (`POST`, `PATCH`)
- `name` — mandatory, 1-255 characters, unique ignoring case
- `short_name` — abbreviation, optional, up to 50 characters; empty clears it. Two departments may have the same one

#### Error responses
- `400` - validation not passed
- `401` / `403` - not signed in / no permission
- `404` - department does not exist
- `409` - name is taken, or the department to delete is used in an employment

### Data model
- `employment.department`, created by `docker/initdb/08_employment_department.sql`

### Business rules
- a department that is closed or not used any more is made inactive instead of deleted. It stays in the employments that
  have it, also current ones, but cannot be chosen for others (`409` when hiring or editing). It can be made active again
- only a department that no employment has can be deleted, e.g. one added by mistake
- an inactive department keeps its name: another one cannot have the same
- employments refer to the department, so a new name also shows in past employments. When someone moves
  to another department, end the position in the employment and add it again with the new department, instead of renaming this one
- the employees list shows the short name if there is one, with the full name as a tooltip; other places show the full name

### UI
- «Відділ кадрів» in the top bar → «Підрозділи» (`/hr/departments`); actions are disabled without their permission
- An alphabetical index: departments are grouped by first letter. Search by name or short name, and a switch between active (at first),
  inactive and all, with the number of each
- Clicking a name edits it; the «⋮» menu next to it also changes the status and deletes
- «Імпорт» opens the import from a CSV file, see [department-import.md](department-import.md)

### Out of scope
- departments inside other departments, heads of departments
