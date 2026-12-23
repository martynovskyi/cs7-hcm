## Spec fields

### Summary
Add and update people from a CSV file. The user first sees what the file contains, decides about rows
that look like existing people, and only then confirms.

### Actors / permissions
- `person:read`, `person:create` and `person:update` together, because an import shows, adds and changes people

### API contract
- POST `/api/v1/people/import/preview` — multipart with `file`; saves nothing. Returns `{ rows }`, where a row has
  `line`, `status`, the person's fields, `error`, `matches` (existing people) and `duplicate_of` (line of an earlier row)
- POST `/api/v1/people/import` — `{ rows: [{ person_id, person }] }`; without `person_id` a new person is created.
  Returns `{ created, updated }`

#### Error responses
- `400` - not a readable CSV, no records, no surname or name column, over 5000 records, a row is not valid,
  or two rows update the same person
- `401` / `403` - not signed in / no permission
- `404` - the person to update does not exist
- `413` - file over 2 MB

### Data model
- no tables of its own

### Business rules
- File: comma, semicolon or tab separated; UTF-8 or windows-1251. The first row names the columns, in Ukrainian or English
  («Прізвище»/`surname`, «Ім'я»/`name`, «По батькові»/`patronymic`, «Дата народження»/`birth_date`), in any order; others are
  ignored. Dates are `ДД.ММ.РРРР` or `yyyy-MM-dd`
- A row matches a person with the same surname and name, ignoring case, extra spaces and the kind of apostrophe
- Row status:

| `status` | Meaning | Default action |
|---|---|---|
| `new` | matches nobody | create |
| `conflict` | matches existing people | the user decides |
| `duplicate` | matches only an earlier row of the file | the user decides |
| `unchanged` | matches one person and adds nothing | skip |
| `invalid` | cannot be saved | always skipped |

- An update never erases data: empty cells keep the existing value
- The import is all or nothing
- The file is not stored: the client sends the rows back when confirming, and they are validated again

### UI
- «Люди» → «Імпорт» (`/people/import`): number of rows per status (also a filter), a table with an action for each row, and
  buttons that settle all undecided rows at once. Import is possible once nothing is undecided

### Out of scope
- Excel workbooks (save them as CSV), choosing columns by hand, undoing an import, configurable comparison
