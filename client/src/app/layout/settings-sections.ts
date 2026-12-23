export interface SettingsSection {
  path: string;
  label: string;
  icon: string;
  // Permission needed to see the section.
  permission: string;
}

export interface SettingsGroup {
  label: string;
  sections: SettingsSection[];
}

// Each section also needs a child route of /settings in app.routes.ts.
export const SETTINGS_GROUPS: SettingsGroup[] = [
  {
    label: 'Керування доступом',
    sections: [
      { path: '/settings/iam/accounts', label: 'Користувачі', icon: 'group', permission: 'account:read' },
      { path: '/settings/iam/roles', label: 'Ролі', icon: 'admin_panel_settings', permission: 'role:read' },
    ],
  },
];

export function firstAllowedSection(hasPermission: (permission: string) => boolean): SettingsSection | undefined {
  return SETTINGS_GROUPS.flatMap((g) => g.sections).find((s) => hasPermission(s.permission));
}
