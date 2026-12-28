## Spec fields

### Summary
View, create, rename and delete the positions that people are hired for.

### Actors / permissions
- `position:read` — open the page
- `position:create`, `position:update`, `position:delete` — create, rename and delete positions
- The list itself can also be read with `employment:read`, because hiring needs it
- Admin has all of them, ReadOnly has `position:read`

### API contract
- GET `/api/v1/positions` — all positions by name: `[{ id, name }]`
- POST `/api/v1/positions` — `201`, returns the position
- PATCH `/api/v1/positions/:id` — `200`, returns the position
- DELETE `/api/v1/positions/:id` — `204`

#### Body (`POST`, `PATCH`)
- `name` — mandatory, 1-255 characters, unique ignoring case

#### Error responses
- `400` - validation not passed
- `401` / `403` - not signed in / no permission
- `404` - position does not exist
- `409` - name is taken, or the position to delete is used in an employment

### Data model
- `employment.position`, created by `docker/initdb/04_employment.sql`

### Business rules
- employments refer to the position, so a new name also shows in past employments. When someone gets a
  different job, choose another position instead of renaming this one

### UI
- «Відділ кадрів» in the top bar → «Посади» (`/hr/positions`); each button is disabled without its permission
- «Імпорт» opens the import from a CSV file, see [position-import.md](position-import.md)

### Out of scope
- departments, grades, salaries, codes of the national classifier of occupations
