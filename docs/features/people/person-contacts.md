## Spec fields

### Summary
Keep the contacts of a person and, as a backup, the contacts of their relatives.

### Actors / permissions
- `person:read` — view contacts
- `person:update` — add, edit and delete them: contacts are part of the data about a person

### API contract
- GET `/api/v1/people/:id/contacts` — a list of contacts, primary ones first
- POST `/api/v1/people/:id/contacts` — `201`, returns the contact
- PATCH `/api/v1/contacts/:id` — `200`, returns the contact
- DELETE `/api/v1/contacts/:id` — `204`

#### Body (`POST`, `PATCH`)
The full wanted data: an absent optional field is cleared.
- `relative_name` — up to 255 characters; empty when the contact is the person's own
- `kinship` — optional, up to 100 characters, e.g. «мати»; only together with `relative_name`
- `type` — mandatory: `phone`, `email`, `messenger` or `other`
- `value` — mandatory, 1-255 characters, see the formats below
- `note` — optional, up to 500 characters, e.g. which messenger or when to call
- `is_primary` — optional, `false` by default

#### Error responses
- `400` - validation not passed
- `401` / `403` - not signed in / no permission
- `404` - person or contact does not exist

### Data model
- `people.person_contact`, created by `docker/initdb/06_people_contact.sql`. Rows are deleted together with the person

### Formats
The server checks the value (`ContactValue`) and stores it in one form; the client has the same rules (`contact.format.ts`).

| Type | Accepted | Stored | Shown |
|---|---|---|---|
| `phone` | Ukrainian number with or without the country code; a foreign one with `+` or `00`; 3-6 digits for short and internal numbers. Spaces, brackets, dots and dashes are ignored | `+380440000001`, `+48120000000`, `102` | Ukrainian: `+380 44 000 00 01`; others as stored |
| `email` | An email address, also with a Cyrillic domain | Domain in lower case | as stored |
| `messenger` | Username, full phone number or `http(s)` link; `t.me/…`, `wa.me/…`, `m.me/…` and `signal.me/…` also without `https://` | Phones as above, links with `https://` | Phones as above |
| `other` | Any text | as entered | as stored |

Contacts saved before these rules are shown formatted, but are stored in the new form only after the next edit.

### Business rules
- there is at most one primary contact of each type among the person's own contacts, and one among those of
  relatives. Marking another one as primary takes the mark off the previous one
- contacts are personal data and are not logged

### UI
- Two tables on the page of a person (`/people/:id`): «Контакти» and «Резервні контакти родичів». Phones, emails and
  messenger links can be clicked. In the form, a value is formatted when the field loses focus, and an
  empty phone field starts with `+380` when it gets focus. Long text wraps and the field
  grows with it; Enter saves the form
- Each button is disabled without its permission

### Out of scope
- importing and searching by contacts
- relatives as people of their own
