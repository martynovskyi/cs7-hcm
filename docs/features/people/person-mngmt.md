## Spec fields

### Summary
View, search, create, edit and delete people: the general data that employment, enrollment and other
records will refer to.

### Actors / permissions
- `person:read` — view the list and one person
- `person:create`, `person:update`, `person:delete` — create, edit and delete people
- Admin has all of them, ReadOnly has `person:read`

### API contract
- GET `/api/v1/people?page=&limit=&search=&sort=&order=` — `{ data, total, page, limit }`
  - `sort` — `full_name` (default: surname, then name) or `birth_date` (people without one come last)
  - `order` — `asc` (default) or `desc`
- GET `/api/v1/people/:id` — one person, plus `created_at`, `created_by`, `updated_at`, `updated_by`
- POST `/api/v1/people` — `201`, returns the person
- PATCH `/api/v1/people/:id` — `200`, returns the person
- DELETE `/api/v1/people/:id` — `204`

#### Body (`POST`, `PATCH`)
The full wanted data: an absent optional field is cleared.
- `surname`, `name` — mandatory, 1-255 characters
- `patronymic` — optional, up to 255 characters
- `birth_date` — optional, `yyyy-MM-dd`, from 1900-01-01 until today

#### Error responses
- `400` - validation not passed
- `401` / `403` - not signed in / no permission
- `404` - person does not exist
- `409` - the person to delete still has related records, such as an employment

### Data model
- `people.person`, created by `docker/initdb/05_people_person.sql`. Names use the `uk-x-icu` collation, so that
  Ukrainian letters are sorted alphabetically and search ignores case

### Business rules
- `search` matches any part of «surname name patronymic» or «name surname», ignoring case
- namesakes are allowed, even with the same birth date
- names and birth dates are personal data and are not logged

### UI
- «Люди» in the top bar (`/people`): a searchable table, sorted by clicking a column header. A row opens the person (`/people/:id`), where they
  can be edited or, after confirmation, deleted. «Працевлаштування» opens their employments and needs `employment:read`
- Each button is disabled without its permission

### Out of scope
- employment, see [employment-mngmt.md](../employment/employment-mngmt.md)
- contacts, see [person-contacts.md](person-contacts.md)
- enrollment, notes, reminders
- linking a person to an account, and with it the `own` scope
