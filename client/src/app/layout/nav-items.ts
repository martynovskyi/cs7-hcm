export interface NavItem {
  path: string;
  label: string;
  // Permission needed for the item to be enabled.
  permission: string;
}

export const NAV_ITEMS: NavItem[] = [{ path: '/accounts', label: 'Користувачі', permission: 'identity:read' }];
