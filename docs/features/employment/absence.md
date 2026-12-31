## Spec fields

### Summary
Keep the days off that an employee takes and the vacation days left unused for past periods. Both belong to one
employment: a person with two jobs, or hired again, has separate ones for each.

For now the data is only stored. Later the balances are meant to be worked out from the time worked, the labour law
and the days taken.

### Actors / permissions
- `absence:read` — see days off and balances. The page they are on, the employee profile, also needs `employment:read`
- `absence:create`, `absence:update`, `absence:delete` — add, edit and delete both days off and balances
- Admin has all of them, ReadOnly has `absence:read`

### API contract
- GET `/api/v1/employments/:id/absences` — `{ balances: [Balance], absences: [Absence] }`, latest first
- POST `/api/v1/employments/:id/absences` — `201`, returns the absence
- PATCH `/api/v1/absences/:id` — `200`, returns the absence
- DELETE `/api/v1/absences/:id` — `204`
- POST `/api/v1/employments/:id/vacation-balances` — `201`, returns the balance
- PATCH `/api/v1/vacation-balances/:id` — `200`, returns the balance
- DELETE `/api/v1/vacation-balances/:id` — `204`

`Absence` is `{ id, type, start_date, end_date, days }`, `Balance` is the same without `type`.

#### Body (`POST`, `PATCH`)
All fields are mandatory. Dates are `yyyy-MM-dd`, from 1900-01-01.
- `type` — only for absences: `vacation`, `sick`, `unpaid` or `other`
- `start_date`, `end_date` — first and last day, both included
- `days` — a whole number. For absences from 1 to the number of days in the period, for balances from 0 to 366

#### Error responses
- `400` - validation not passed, the end is before the start, more days than in the period, or days off outside the employment
- `401` / `403` - not signed in / no permission
- `404` - employment, absence or balance does not exist
- `409` - the period overlaps another absence, or another balance, of the same employment

### Data model
- `employment.absence` and `employment.vacation_balance`, created by `docker/initdb/10_employment_absence.sql`; both refer to
  `employment.employment`

### Business rules
- an absence does not change a balance, and only vacations concern balances at all
- `days` of an absence may be fewer than in its period, e.g. because of public holidays. The form suggests the calendar days
- days off have to be between the first and the last day of the employment, if they are known; time between two positions is not checked. This is checked when saving days off, not when the
  dates of the employment change later
- the period of a balance may go beyond the employment, e.g. the calendar year in which the person was hired
- an employment that has days off or balances cannot be deleted (`409`)
- who is away and why is personal data and is not logged

### UI
- the sections «Залишки відпусток», with their total, and «Відсутності» of the employee profile (`/hr/employees/:id`),
  see [employment-mngmt.md](employment-mngmt.md)
- in the balance form, «Обрати рік» fills the period with a calendar year (1 January – 31 December): the current one or
  one of the nine before it. The dates can still be changed, e.g. for other periods

### Out of scope
- working out balances, days earned, requests and approval, public holidays, a calendar of who is away
- the `own` scope
