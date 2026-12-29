// Whose records a permission covers: the person's own or everyone's.
export type Scope = 'own' | 'all';

export interface Role {
  id: number;
  name: string;
}

export interface RolePermission {
  name: string;
  scope: Scope;
}

export interface RoleDetail extends Role {
  permissions: RolePermission[];
}

export interface PermissionInfo {
  name: string;
  // Scopes a role may hold this permission with.
  scopes: Scope[];
}

export const SCOPE_LABELS: Record<Scope, string> = { own: 'Лише власні дані', all: 'Усі дані' };

const AREA_LABELS: Record<string, string> = {
  account: 'Користувачі',
  role: 'Ролі',
  person: 'Люди',
  employment: 'Працевлаштування',
  position: 'Посади',
  department: 'Підрозділи',
  absence: 'Відпустки та відсутності',
};

// Features the areas belong to, named and ordered as in the app's menu. An area missing here goes to
// OTHER_GROUP.
const GROUPS: { label: string; areas: string[] }[] = [
  { label: 'Люди', areas: ['person'] },
  { label: 'Відділ кадрів', areas: ['employment', 'absence', 'position', 'department'] },
  { label: 'Керування доступом', areas: ['account', 'role'] },
];
const OTHER_GROUP = 'Інше';

// In the order of the grid's columns.
const OPERATION_LABELS: Record<string, string> = {
  read: 'Перегляд',
  create: 'Створення',
  update: 'Редагування',
  delete: 'Видалення',
};

export interface PermissionArea {
  name: string;
  label: string;
  // Follow the grid's `operations`; null where the area has no such operation.
  cells: (PermissionInfo | null)[];
}

export interface PermissionGroup {
  label: string;
  areas: PermissionArea[];
  // Everything in the group.
  permissions: PermissionInfo[];
}

export interface PermissionGrid {
  operations: { name: string; label: string }[];
  groups: PermissionGroup[];
}

// Arranges `<area>:<operation>` permissions as areas (rows, grouped by feature) by operations (columns).
// Names without a label are shown as they are, so that a permission added on the server never goes missing.
export function permissionGrid(permissions: PermissionInfo[]): PermissionGrid {
  const byName = new Map(permissions.map((p) => [p.name, p]));
  const split = permissions.map((p) => p.name.split(':'));
  const present = new Set(split.map(([, operation = '']) => operation));
  const known = Object.keys(OPERATION_LABELS);
  const operations = [...known, ...[...present].filter((o) => !known.includes(o))];
  const areas = [...new Set(split.map(([area = '']) => area))];
  const grouped = GROUPS.flatMap((g) => g.areas);
  const groups = [...GROUPS, { label: OTHER_GROUP, areas: areas.filter((a) => !grouped.includes(a)) }];
  return {
    operations: operations.map((name) => ({ name, label: OPERATION_LABELS[name] ?? name })),
    groups: groups
      .map((group) => {
        const rows = group.areas
          .filter((name) => areas.includes(name))
          .map((name) => ({
            name,
            label: AREA_LABELS[name] ?? name,
            cells: operations.map((operation) => byName.get(`${name}:${operation}`) ?? null),
          }));
        return { label: group.label, areas: rows, permissions: rows.flatMap((r) => r.cells).filter((c) => c !== null) };
      })
      .filter((group) => group.areas.length > 0),
  };
}
