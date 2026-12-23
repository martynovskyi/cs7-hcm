import type { Routes } from '@angular/router';
import { settingsIndexGuard } from './layout/settings.guard';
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
        path: 'settings',
        loadComponent: () => import('./layout/settings').then((m) => m.Settings),
        children: [
          { path: '', pathMatch: 'full', canActivate: [settingsIndexGuard], children: [] },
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
