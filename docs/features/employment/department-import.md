## Spec fields

### Summary
Add departments from a CSV file. The user first sees what the file contains, may leave some departments out, and only
then confirms. Works like the [import of people](../people/person-import.md), but never changes existing records.

### Actors / permissions
- `department:read` and `department:create` together, because an import shows and adds departments

### API contract
- POST `/api/v1/departments/import/preview` — multipart with `file`; saves nothing. Returns `{ rows }`, where a row has
  `line`, `status`, `name`, `short_name`, `error`, `existing` (the department with this name) and `duplicate_of` (line of an earlier row)
- POST `/api/v1/departments/import` — `{ rows: [{ name, short_name }] }`. Returns `{ created }`

#### Error responses
- `400` - not a readable CSV, no records, no name column, over 5000 records, or a row is not valid
- `401` / `403` - not signed in / no permission
- `409` - a name is taken, e.g. created by someone else after the preview
- `413` - file over 2 MB

### Data model
- no tables of its own

### Business rules
- File: comma, semicolon or tab separated; UTF-8 or windows-1251. The first row names the columns; the name is in «Назва»,
  «Підрозділ», «Назва підрозділу», «Відділ», `name` or `department`, and the optional abbreviation in
  «Скорочення», «Скорочена назва», «Коротка назва», «Абревіатура» or `short_name`. Other columns are ignored, and so are rows with neither
- Names are compared ignoring case, extra spaces and the kind of apostrophe
- Row status:

| `status` | Meaning | Action |
|---|---|---|
| `new` | no such department yet | create, unless the user unticks it |
| `existing` | there is such a department | always skipped, its short name and status stay as they are |
| `duplicate` | repeats an earlier row of the file | always skipped |
| `invalid` | cannot be saved | always skipped |

- The import is all or nothing
- The file is not stored: the client sends the rows back when confirming, and they are validated again

### UI
- «Відділ кадрів» → «Підрозділи» → «Імпорт» (`/hr/departments/import`): number of rows per status (also a filter) and a table with a checkbox for each
  new department

### Out of scope
- Excel workbooks (save them as CSV), changing existing departments, undoing an import
