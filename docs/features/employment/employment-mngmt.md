## Spec fields

### Summary
Hire people, dismiss them and see who works or worked where. An employment is one period of work, so
a person who is hired again gets another one and the history stays. It has one or more positions with
their FTE, e.g. 50% accountant and 50% lawyer.

### Actors / permissions
- `employment:read` — view the list and the employments of one person
- `employment:create`, `employment:update`, `employment:delete` — hire, edit or dismiss, delete a mistaken record
- Admin has all of them, ReadOnly has `employment:read`

### API contract
- GET `/api/v1/employments?page=&limit=&search=&status=&sort=&order=` — `{ data, total, page, limit }`
  - `status` — `current`, `upcoming`, `ended` or `all` (default)
  - `sort` — `full_name` (default), `position` (the main one), `start_date` or `end_date` (those without the date come last)
  - `order` — `asc` (default) or `desc`
- GET `/api/v1/people/:id/employments` — all employments of a person, latest first
- POST `/api/v1/people/:id/employments` — `201`, returns the employment
- PATCH `/api/v1/employments/:id` — `200`, returns the employment
- DELETE `/api/v1/employments/:id` — `204`

An employment is `{ id, person: { id, surname, name, patronymic }, positions: [{ position: { id, name }, fte }], start_date, end_date, status }`.

#### Body (`POST`, `PATCH`)
The full wanted data: an absent date is cleared, and the positions replace the current ones.
- `positions` — 1-10 items, each position once
  - `position_id` — mandatory
  - `fte` — mandatory, a whole number from 1 to 200: percent of a full-time job (100 is full time)
- `start_date` — optional, `yyyy-MM-dd`, from 1900-01-01; may be in the future. Empty means it is not known
- `end_date` — optional, the last day of work, from 1900-01-01 and not before `start_date`

#### Error responses
- `400` - validation not passed, or a position is repeated
- `401` / `403` - not signed in / no permission
- `404` - person, position or employment does not exist
- `409` - the person already has this position in an overlapping period

### Data model
- `employment.employment`, created by `docker/initdb/04_employment.sql`; refers to `people.person`
- `employment.employment_position` — a position and its FTE within an employment; refers to `employment.position`

### Business rules
- `search` matches the full name or the position, ignoring case
- the position added first is the main one: it is shown first and used for sorting
- a person may have several employments at the same time, but not with the same position
- `status` is worked out from the dates and never stored; "today" is taken in the server's time zone
- an employment with an unknown start date counts as already started, and overlaps any earlier period with the same position
- the FTE limit applies to each position; the total is shown in the form but not limited
- the positions of an employment have no dates of their own. To keep a former position in the history, end the employment and add a new one
- dismissing is setting the end date. It does not block the person's account
- a person who has an employment cannot be deleted (`409`)
- who works where is personal data and is not logged

### UI
- «Відділ кадрів» in the top bar → «Працівники» (`/hr/employees`): a searchable, sortable table with a filter by status, which starts
  with current employees. «Прийняти на роботу» also needs `person:read`, to choose the person
- «Працевлаштування» (`/people/:id/employments`), opened with a button on the person's page: the history, hiring,
  editing and deleting. Also needs `person:read`
- Each button is disabled without its permission

### Out of scope
- creating a person while hiring: add them in «Люди» first
- departments, salary, contract type, documents, history of changes within one employment
- the `own` scope
