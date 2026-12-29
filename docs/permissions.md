# Permission operations

A permission is `<area>:<operation>`, e.g. `person:update`. There are four operations:

| Operation | In the UI | Allows |
|---|---|---|
| `read` | «Перегляд» | See lists and details |
| `create` | «Створення» | Add a new record |
| `update` | «Редагування» | Change an existing record |
| `delete` | «Видалення» | Remove a record for good |

- There is no `write`: a role gets exactly the operations it needs.
- An operation never includes another one. To edit a record, a role needs both `read` and `update`.
  The role editor adds `read` by itself.
- Add another operation only when a feature needs different people to do it, e.g. `approve`.
- An area has only the operations that make sense for it:

| Area | `read` | `create` | `update` | `delete` |
|---|---|---|---|---|
| `account` | ✓ | ✓ | ✓ | – |
| `role` | ✓ | ✓ | ✓ | ✓ |
| `person` | ✓ | ✓ | ✓ | ✓ |
| `employment` | ✓ | ✓ | ✓ | ✓ |
| `position` | ✓ | ✓ | ✓ | ✓ |
| `department` | ✓ | ✓ | ✓ | ✓ |
| `absence` | ✓ | ✓ | ✓ | ✓ |

The role editor groups areas by feature, as in the app's menu. Add a new area to `GROUPS` and `AREA_LABELS` in
`client/src/app/features/iam/role/role.types.ts`; until then it is shown under «Інше».

`person` also covers the contacts of a person and of their relatives: adding, changing and deleting a contact are all
`person:update`.

Importing people needs `person:read`, `person:create` and `person:update` together.
Importing positions needs `position:read` and `position:create`, and importing departments `department:read` and
`department:create`.

Dismissing someone is `employment:update`; `employment:delete` is for records made by mistake. The lists of
positions and departments can also be read with `employment:read`, because hiring needs them.

`absence` covers both days off and vacation balances. They are shown on the employee profile, which needs `employment:read`.
The vacation balance report needs both `employment:read` and `absence:read`.

Accounts are blocked, not deleted, because other records refer to them. Blocking, resetting a password
and giving or removing roles are `account:update`; choosing the roles also needs `role:read`. Nobody can
hand out or take over access they do not have themselves (`GrantGuard`).
