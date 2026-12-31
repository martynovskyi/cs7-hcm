## Spec fields

### Summary
Hire people, dismiss them and see who works or worked where. An employment says that a person has
the role of an employee. It has one or more positions, each with its dates and FTE, e.g. 50% accountant and 50% lawyer,
or accountant first and lawyer later, and each may name the department it is in.

### Actors / permissions
- `employment:read` — view the list and the employments of one person
- `employment:create`, `employment:update`, `employment:delete` — hire, edit or dismiss, delete a mistaken record
- Admin has all of them, ReadOnly has `employment:read`

### API contract
- GET `/api/v1/employments?page=&limit=&search=&status=&sort=&order=` — `{ data, total, page, limit }`
  - `status` — `current`, `upcoming`, `ended` or `all` (default)
  - `sort` — `full_name` (default), `position` (the main one), `start_date` or `end_date` of the whole employment (those without the date come last)
  - `order` — `asc` (default) or `desc`
- GET `/api/v1/employments/:id` — one employment
- GET `/api/v1/people/:id/employments` — all employments of a person, latest first
- POST `/api/v1/people/:id/employments` — `201`, returns the employment
- PATCH `/api/v1/employments/:id` — `200`, returns the employment
- DELETE `/api/v1/employments/:id` — `204`

An employment is `{ id, person: { id, surname, name, patronymic }, positions: [{ position: { id, name, status }, department: { id, name, short_name, status } | null, fte, start_date, end_date, status }], start_date, end_date, status }`.
The last three are worked out from the positions, see the business rules.

#### Body (`POST`, `PATCH`)
The full wanted data: the positions replace the current ones, and an absent date is cleared.
- `positions` — 1-10 items, including former ones. The same position in the same department may be repeated only in periods that do not overlap
  - `position_id` — mandatory
  - `department_id` — optional; empty means it is not known
  - `fte` — mandatory, a whole number from 1 to 200: percent of a full-time job (100 is full time)
  - `start_date` — optional, `yyyy-MM-dd`, from 1900-01-01; may be in the future. Empty means it is not known
  - `end_date` — optional, the last day in the position, from 1900-01-01 and not before `start_date`

#### Error responses
- `400` - validation not passed, or a position is repeated in the same department in overlapping periods
- `401` / `403` - not signed in / no permission
- `404` - person, position, department or employment does not exist
- `409` - the person already has this position in this department in an overlapping period, or a position or department is inactive and the employment does not have it yet;
  or the employment to delete has days off or vacation balances, see [absence.md](absence.md)

### Data model
- `employment.employment`, created by `docker/initdb/09_employment_employment.sql`; refers to `people.person`
- `employment.employment_position` — a position, its department, FTE and dates within an employment; refers to `employment.position` and `employment.department`

### Business rules
- `search` matches the full name, the position or the department (full or short name), ignoring case. With
  `status=current` only positions held now are searched
- `start_date` of an employment is the earliest one of its positions and `end_date` the latest one. Each is empty if it is
  for any of the positions
- an employment is `current` if any of its positions is, otherwise `upcoming` if any of them is, otherwise `ended`. There may
  be time between two positions
- the main position is the one added first among those with the status of the employment; it is used for sorting
- a person may have several employments at the same time, but not with the same position in the same department.
  An empty department counts as a department of its own
- `status` is worked out from the dates and never stored; "today" is taken in the server's time zone
- a position with an unknown start date counts as already started, and overlaps any earlier period with the same position and department
- the FTE limit applies to each position; the total of those that have not ended is shown in the form but not limited
- to move someone to another position, set the end date of the old one and add the new one; the history stays
- dismissing is setting the end date of every position. Someone who is hired again gets another employment, or a new
  position in the same one. Dismissing does not block the person's account
- a person who has an employment cannot be deleted (`409`)
- who works where is personal data and is not logged

### UI
- «Відділ кадрів» in the top bar → «Працівники» (`/hr/employees`): a searchable, sortable table with a filter by status, which starts
  with current employees. It shows the positions that have the status of the employment: for current employees, those held now. «Прийняти на роботу» also needs `person:read`, to choose the person
- «Працевлаштування» (`/people/:id/employments`), opened with a button on the person's page: the history, hiring,
  editing and deleting. Also needs `person:read`
- The employee profile (`/hr/employees/:id`, the id of the employment), opened with a click on the name or from the «⋮» menu of a row:
  - the name of the person, with a link to their page, where it is changed; the link needs `person:read`
  - «Робота» — positions, dates and status, with editing and deleting
  - [vacation balances and absences](absence.md), with `absence:read`
  - «Інші працевлаштування» — links to the profiles of the person's other employments, if there are any
- Editing and deleting are also in the «⋮» menu of each row. Each action is disabled without its permission

### Out of scope
- creating a person while hiring: add them in «Люди» first
- salary, contract type, documents
- the `own` scope
