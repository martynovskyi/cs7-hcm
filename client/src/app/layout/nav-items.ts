export interface NavItem {
  path: string;
  label: string;
  // Permission needed for the item to be enabled.
  permission: string;
}

// Everyday pages, shown in the top bar and the mobile drawer. Administration belongs in
// settings-sections.ts.
export const NAV_ITEMS: NavItem[] = [{ path: '/people', label: 'Люди', permission: 'person:read' }];
