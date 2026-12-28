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

// In the order of the grid's columns.
const OPERATION_LABELS: Record<string, string> = {
  read: 'Перегляд',
  create: 'Створення',
  update: 'Редагування',
  delete: 'Видалення',
};

export interface PermissionGrid {
  operations: { name: string; label: string }[];
  // `cells` follow `operations`; null where the area has no such operation.
  areas: { name: string; label: string; cells: (PermissionInfo | null)[] }[];
}

// Arranges `<area>:<operation>` permissions as areas (rows) by operations (columns). Names without a
// label are shown as they are, so that a permission added on the server never goes missing.
export function permissionGrid(permissions: PermissionInfo[]): PermissionGrid {
  const byName = new Map(permissions.map((p) => [p.name, p]));
  const split = permissions.map((p) => p.name.split(':'));
  const present = new Set(split.map(([, operation = '']) => operation));
  const known = Object.keys(OPERATION_LABELS);
  const operations = [...known, ...[...present].filter((o) => !known.includes(o))];
  const areas = [...new Set(split.map(([area = '']) => area))];
  return {
    operations: operations.map((name) => ({ name, label: OPERATION_LABELS[name] ?? name })),
    areas: areas.map((name) => ({
      name,
      label: AREA_LABELS[name] ?? name,
      cells: operations.map((operation) => byName.get(`${name}:${operation}`) ?? null),
    })),
  };
}
