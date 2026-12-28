export interface Section {
  path: string;
  label: string;
  icon: string;
  // Permission needed to see the section.
  permission: string;
}

export interface SectionGroup {
  // Omit it when the area has only one group.
  label?: string;
  sections: Section[];
}

// Each section also needs a child route of its area in app.routes.ts.
export const SETTINGS_GROUPS: SectionGroup[] = [
  {
    label: 'Керування доступом',
    sections: [
      { path: '/settings/iam/accounts', label: 'Користувачі', icon: 'group', permission: 'account:read' },
      { path: '/settings/iam/roles', label: 'Ролі', icon: 'admin_panel_settings', permission: 'role:read' },
    ],
  },
];

export const HR_GROUPS: SectionGroup[] = [
  {
    sections: [
      { path: '/hr/employees', label: 'Працівники', icon: 'badge', permission: 'employment:read' },
      { path: '/hr/positions', label: 'Посади', icon: 'work', permission: 'position:read' },
      { path: '/hr/departments', label: 'Підрозділи', icon: 'domain', permission: 'department:read' },
      { path: '/hr/reports', label: 'Звіти', icon: 'summarize', permission: 'employment:read' },
    ],
  },
];

export function firstAllowedSection(
  groups: SectionGroup[],
  hasPermission: (permission: string) => boolean,
): Section | undefined {
  return groups.flatMap((g) => g.sections).find((s) => hasPermission(s.permission));
}
