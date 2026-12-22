import type { Routes } from '@angular/router';
import { authGuard, guestGuard } from './shared/auth.guards';

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    title: 'Вхід — CS7 HCM',
    loadComponent: () => import('./features/identity/auth/login').then((m) => m.Login),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/shell').then((m) => m.Shell),
    children: [
      { path: '', pathMatch: 'full', loadComponent: () => import('./layout/home').then((m) => m.Home) },
      {
        path: 'accounts',
        loadComponent: () => import('./features/identity/account/accounts').then((m) => m.Accounts),
      },
      {
        path: 'accounts/:id',
        loadComponent: () => import('./features/identity/account/account-detail').then((m) => m.AccountDetail),
      },
      {
        path: 'me',
        loadComponent: () => import('./features/identity/account/account-detail').then((m) => m.AccountDetail),
      },
    ],
  },
  { path: '**', redirectTo: '' },
];
