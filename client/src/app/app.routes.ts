import type { Routes } from '@angular/router';
import { HR_GROUPS, SETTINGS_GROUPS } from './layout/sections';
import { firstSectionGuard } from './layout/sections.guard';
import { authGuard, guestGuard } from './shared/auth.guards';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    title: 'Вхід — CS7 HCM',
    loadComponent: () => import('./features/iam/auth/login').then((m) => m.Login),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell').then((m) => m.Shell),
    children: [
      { path: '', pathMatch: 'full', loadComponent: () => import('./layout/home').then((m) => m.Home) },
      { path: 'people', loadComponent: () => import('./features/people/person/people').then((m) => m.People) },
      {
        path: 'people/import',
        loadComponent: () => import('./features/people/person-import/person-import').then((m) => m.PersonImport),
      },
      {
        path: 'people/:id',
        loadComponent: () => import('./features/people/person/person-detail').then((m) => m.PersonDetail),
      },
      {
        path: 'people/:id/employments',
        loadComponent: () =>
          import('./features/employment/employment/person-employments').then((m) => m.PersonEmployments),
      },
      {
        path: 'hr',
        data: { heading: 'Відділ кадрів', groups: HR_GROUPS, fullWidth: true },
        loadComponent: () => import('./layout/section-area').then((m) => m.SectionArea),
        children: [
          { path: '', pathMatch: 'full', canActivate: [firstSectionGuard(HR_GROUPS)], children: [] },
          {
            path: 'employees',
            loadComponent: () => import('./features/employment/employment/employees').then((m) => m.Employees),
          },
          {
            path: 'employees/:id',
            loadComponent: () =>
              import('./features/employment/employment/employee-profile').then((m) => m.EmployeeProfile),
          },
          {
            path: 'positions',
            loadComponent: () => import('./features/employment/position/positions').then((m) => m.Positions),
          },
          {
            path: 'positions/import',
            loadComponent: () =>
              import('./features/employment/position-import/position-import').then((m) => m.PositionImport),
          },
          {
            path: 'departments',
            loadComponent: () => import('./features/employment/department/departments').then((m) => m.Departments),
          },
          {
            path: 'departments/import',
            loadComponent: () =>
              import('./features/employment/department-import/department-import').then((m) => m.DepartmentImport),
          },
          {
            path: 'reports',
            loadComponent: () => import('./features/employment/report/reports').then((m) => m.Reports),
          },
        ],
      },
      {
        path: 'settings',
        data: { heading: 'Налаштування', groups: SETTINGS_GROUPS, fullWidth: true },
        loadComponent: () => import('./layout/section-area').then((m) => m.SectionArea),
        children: [
          { path: '', pathMatch: 'full', canActivate: [firstSectionGuard(SETTINGS_GROUPS)], children: [] },
          {
            path: 'iam/accounts',
            loadComponent: () => import('./features/iam/account/accounts').then((m) => m.Accounts),
          },
          {
            path: 'iam/accounts/:id',
            loadComponent: () => import('./features/iam/account/account-detail').then((m) => m.AccountDetail),
          },
          { path: 'iam/roles', loadComponent: () => import('./features/iam/role/roles').then((m) => m.Roles) },
        ],
      },
      // Addresses used up to v0.1.1.
      { path: 'accounts', pathMatch: 'full', redirectTo: '/settings/iam/accounts' },
      { path: 'accounts/:id', redirectTo: '/settings/iam/accounts/:id' },
      {
        path: 'me',
        loadComponent: () => import('./features/iam/account/account-detail').then((m) => m.AccountDetail),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
