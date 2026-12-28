import { HR_GROUPS } from './sections';

export interface NavItem {
  path: string;
  label: string;
  // The item is enabled with any of these permissions.
  permissions: string[];
}

// Everyday pages, shown in the top bar and the mobile drawer. Administration belongs in
// SETTINGS_GROUPS in sections.ts.
export const NAV_ITEMS: NavItem[] = [
  { path: '/people', label: 'Люди', permissions: ['person:read'] },
  {
    path: '/hr',
    label: 'Відділ кадрів',
    permissions: HR_GROUPS.flatMap((g) => g.sections).map((s) => s.permission),
  },
];
