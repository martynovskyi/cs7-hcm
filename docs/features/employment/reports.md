## Spec fields

### Summary
Reports about employees as PDF files, made from the current data on request and not stored. For now there is one:
current employees who have unused vacation days.

### Actors / permissions
- the page needs `employment:read`; the vacation balance report needs `employment:read` and `absence:read` together
- Admin and ReadOnly have both

### API contract
- GET `/api/v1/reports/vacation-balances` — `200`, `application/pdf`

#### Error responses
- `401` / `403` - not signed in / no permission

### Data model
- nothing new: uses `employment.vacation_balance`, see [absence.md](absence.md)

### Business rules
- only employments that are current today, in the server's time zone
- one row per employment, with the positions held today, their departments («—» if not known) and the total of its [vacation balances](absence.md); a person with two jobs
  has a row for each
- employments whose total is 0, or that have no balances, are left out
- days off that were taken do not lower the total, because an absence does not change a balance
- sorted by full name
- the table continues on as many pages as needed, with its header on each. A row is moved whole to the next page, and
  split only if it is higher than a page
- characters that the font does not have are printed as `?`

### UI
- «Відділ кадрів» → «Звіти» (`/hr/reports`): the button «Завантажити PDF» saves the file. It is disabled without the permissions

### Out of scope
- filters, other formats, preview
- the `own` scope
