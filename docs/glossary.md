# Glossary

One concept has one name. Use these terms in code, database, API, UI, docs and commit messages.
When a feature needs a new concept, add it here in the same change.

Status: **exists** is in the code now; **planned** is the agreed name for something not built yet.

## The main distinction

- An **account** is a way to sign in. It says what someone may do in the app.
- A **person** is a human the organization keeps records about. It gives no access to the app.
- A **relation** is what connects a person to the organization, such as employment or enrollment.

A person may have no account (never signs in), and an account may have no person (`master`, an
external accountant). When both exist, they can be linked one to one.

"Employee" and "student" are not separate kinds of record: they are people with an employment or
an enrollment. One person can have both, at the same time or one after the other.

## Access: `iam` domain

`iam` (identity and access management) covers signing in and access only. Personal details such as
birth date belong to `people`.

| Term | In code | In the UI | Meaning | Status |
|---|---|---|---|---|
| Account | `Account`, `iam.account` | «Обліковий запис»; «Користувачі» for the list in settings | Login, password, status and roles | exists |
| Role | `Role`, `iam.role` | «Роль» | A named set of permissions given to accounts | exists |
| Permission | `Permission`, `iam.permission` | «Дозвіл» | Allows one kind of action, e.g. `account:read` | exists |
| Scope | `Scope`, `iam.role_permission.scope` | «Область дії» | Whose records a permission covers: `own` («Лише власні дані») or `all` («Усі дані») | exists |
| Grant | `Grant` | – | A permission together with its scope | exists |

«Користувач» always means someone who signs in, never a person record.

## People: `people` domain

| Term | In code | In the UI | Meaning | Status |
|---|---|---|---|---|
| Person | `Person`, `people.person` | «Людина»; «Люди» for the list and menu | General data: name, surname, patronymic, birth date | exists |
| Import | `PersonImport` | «Імпорт» | Adding and updating people from a CSV file | exists |
| Contact | `PersonContact`, `people.person_contact` | «Контакт» | One way to reach a person: phone, email, messenger or other. Can be **primary** («Основний») among contacts of its type | exists |
| Relative contact | `PersonContact` with `relative_name` | «Резервний контакт родича» | A contact of the person's relative, a backup for when the person cannot be reached. The relative is not a person record | exists |
| Kinship | `kinship` | «Ким доводиться» | Who the relative is to the person, e.g. mother. Not a relation: that word is for the organization | exists |
| Enrollment | `Enrollment`, `people.enrollment` | «Навчання» | One period of study: program or group, start and end dates | planned |
| Note | `Note`, `people.note` | «Нотатка» | Free text about a person, written by an account | planned |
| Reminder | `Reminder`, `people.reminder` | «Нагадування» | Something to do about a person by a date | planned |

## Work: `employment` domain

| Term | In code | In the UI | Meaning | Status |
|---|---|---|---|---|
| Employment | `Employment`, `employment.employment` | «Працевлаштування»; «Працівники» for the list and menu | Says that a person has the role of an employee; has one or more positions. Its dates and status are worked out from them | exists |
| Position | `Position`, `employment.position` | «Посада» | What people are hired as; managed on their own page. Is **active** or **inactive** («Активна» / «Неактивна») | exists |
| Department | `Department`, `employment.department` | «Підрозділ» | A part of the organization where people work: a department, chair, office. A flat list, managed on its own page. May have an abbreviation: `short_name`, «Скорочення». Is **active** or **inactive** («Активний» / «Неактивний») | exists |
| Employment position | `EmploymentPosition`, `employment.employment_position` | «Посада, ставка» | A position held during an employment: its dates, FTE and, if known, department | exists |
| FTE | `fte` | «Ставка» | How much of a full-time job an employment position takes, in percent: 100 is full time | exists |
| Absence | `Absence`, `employment.absence` | «Відсутність» | Days off that an employee takes: a vacation, sick leave, unpaid leave or other; its period and number of days | exists |
| Vacation balance | `VacationBalance`, `employment.vacation_balance` | «Залишок відпустки» | Vacation days left unused for a period, e.g. the previous year. Entered by hand for now | exists |
| Employee profile | `EmployeeProfile`, `/hr/employees/:id` | «Профіль працівника» | The page about one employment: the job, days off and links to the person and their other employments. Not a record of its own | exists |
| Report | `Reports`, `/hr/reports` | «Звіт» | A PDF file made from the current data on request; not stored. For now only the vacation balances of employees | exists |
| HR department | `HR_GROUPS`, `/hr` | «Відділ кадрів» | The area of the app with employees, positions, departments and reports; only navigation, not a record | exists |
| Import | `PositionImport`, `DepartmentImport` | «Імпорт» | Adding positions or departments from a CSV file | exists |

## States of a person

These words describe a person's current state. They are worked out from the relations and have no
table or class of their own:

| Term | In the UI | Meaning |
|---|---|---|
| Employee | «Працівник» | A person with a current employment |
| Student | «Студент» | A person with a current enrollment |
| Former employee / student | «Колишній працівник» / «Колишній студент» | A person who has only ended relations of that kind |

A relation is **current** when it has started (an unknown start date counts as started) and its end date is empty or not yet passed (the end
date is the last day). One that has not started yet is **upcoming**. An employment has no dates of its own: it is current
when any of its positions is, otherwise upcoming when any of them is, otherwise ended.

## Actions

| Action | In the UI | What it does |
|---|---|---|
| Hire | «Прийняти на роботу» | Adds an employment to a new or existing person |
| Dismiss | «Звільнити» | Sets the end date of every position of an employment that has not ended; the person and history stay |
| Enroll | «Зарахувати» | Adds an enrollment to a new or existing person |
| End enrollment | «Завершити навчання» | Sets the end date of an enrollment |
| Block / activate | «Заблокувати» / «Активувати» | Changes an account's status; never used for people |
| Deactivate / activate | «Зробити неактивною / неактивним», «Зробити активною / активним» | Changes the status of a position or a department: an inactive one stays in the employments that have it, but cannot be chosen for others |
| Link account | «Прив'язати обліковий запис» | Connects a person to an account; always done by hand, never by matching emails |

Dismissing someone does not block their account by itself. The app may offer to do both.

## Words to avoid

| Avoid | Use | Why |
|---|---|---|
| user (for a record) | account or person | It can mean either |
| profile (for HR data) | person | "My profile" already means the signed-in user's own account |
| job title | position, «посада» | One word per concept |
| «відділ» (for any department) | «підрозділ» | A chair or an office is not a «відділ» |
| staff, worker, «співробітник» | employee, «працівник» | One word per concept |
| person type | relation | A person can have several relations |

## Naming rules

- Tables and classes are singular (`employment.position`, `Position`); API paths are plural
  (`/api/v1/people`, `/api/v1/people/{id}/employments`).
- Permissions are `<area>:<operation>`; [permissions.md](permissions.md) defines the operations. In the
  `people` and `employment` domains the area is the feature, e.g. `person:read` or `employment:update`, so that access to
  employees and students can be given separately.
- A new kind of relation gets its own noun, table and feature folder, and a row in this file. Do
  not add its fields to `person`.
