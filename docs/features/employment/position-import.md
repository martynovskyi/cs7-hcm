## Spec fields

### Summary
Add positions from a CSV file. The user first sees what the file contains, may leave some positions out, and only
then confirms. Works like the [import of people](../people/person-import.md), but never changes existing records: a
position is only a name.

### Actors / permissions
- `position:read` and `position:create` together, because an import shows and adds positions

### API contract
- POST `/api/v1/positions/import/preview` — multipart with `file`; saves nothing. Returns `{ rows }`, where a row has
  `line`, `status`, `name`, `error`, `existing` (the position with this name) and `duplicate_of` (line of an earlier row)
- POST `/api/v1/positions/import` — `{ rows: [{ name }] }`. Returns `{ created }`

#### Error responses
- `400` - not a readable CSV, no records, no name column, over 5000 records, or a row is not valid
- `401` / `403` - not signed in / no permission
- `409` - a name is taken, e.g. created by someone else after the preview
- `413` - file over 2 MB

### Data model
- no tables of its own

### Business rules
- File: comma, semicolon or tab separated; UTF-8 or windows-1251. The first row names the columns; the name is in «Назва»,
  «Посада», «Назва посади», `name`, `title`, `job_title` or `position`. Other columns are ignored, and so are rows without a name
- Names are compared ignoring case, extra spaces and the kind of apostrophe
- Row status:

| `status` | Meaning | Action |
|---|---|---|
| `new` | no such position yet | create, unless the user unticks it |
| `existing` | there is such a position | always skipped, its status stays as it is |
| `duplicate` | repeats an earlier row of the file | always skipped |
| `invalid` | cannot be saved | always skipped |

- The import is all or nothing
- The file is not stored: the client sends the rows back when confirming, and they are validated again

### UI
- «Відділ кадрів» → «Посади» → «Імпорт» (`/hr/positions/import`): number of rows per status (also a filter) and a table with a checkbox for each
  new position

### Out of scope
- Excel workbooks (save them as CSV), changing existing positions, undoing an import
