## Spec fields

### Summary
View, create, rename, deactivate and delete the positions that people are hired for.

### Actors / permissions
- `position:read` — open the page
- `position:create`, `position:update`, `position:delete` — create, change (also the status) and delete positions
- The list itself can also be read with `employment:read`, because hiring needs it
- Admin has all of them, ReadOnly has `position:read`

### API contract
- GET `/api/v1/positions` — all positions by name: `[{ id, name, status }]`
- POST `/api/v1/positions` — `201`, returns the position
- PATCH `/api/v1/positions/:id` — `200`, returns the position
- PATCH `/api/v1/positions/:id/status` — `{ status: "active" | "inactive" }`; `200`, returns the position
- DELETE `/api/v1/positions/:id` — `204`

#### Body (`POST`, `PATCH`)
- `name` — mandatory, 1-255 characters, unique ignoring case

#### Error responses
- `400` - validation not passed
- `401` / `403` - not signed in / no permission
- `404` - position does not exist
- `409` - name is taken, or the position to delete is used in an employment

### Data model
- `employment.position`, created by `docker/initdb/07_employment_position.sql`

### Business rules
- a position that is not used any more is made inactive instead of deleted. It stays in the employments that have it,
  also current ones, but cannot be chosen for others (`409` when hiring or editing). It can be made active again
- only a position that no employment has can be deleted, e.g. one added by mistake
- an inactive position keeps its name: another one cannot have the same
- employments refer to the position, so a new name also shows in past employments. When someone gets a
  different job, end this position in the employment and add another one instead of renaming it

### UI
- «Відділ кадрів» in the top bar → «Посади» (`/hr/positions`); actions are disabled without their permission
- An alphabetical index: positions are grouped by first letter. Search by name, and a switch between active (at first),
  inactive and all, with the number of each
- Clicking a name edits it; the «⋮» menu next to it also changes the status and deletes
- «Імпорт» opens the import from a CSV file, see [position-import.md](position-import.md)

### Out of scope
- grades, salaries, codes of the national classifier of occupations
