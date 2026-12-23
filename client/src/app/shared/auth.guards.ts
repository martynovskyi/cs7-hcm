import { inject } from '@angular/core';
import { Router, type CanActivateFn } from '@angular/router';
import { map } from 'rxjs';
import { AuthService } from './auth.service';

// Lets signed-in users through once their permissions are known, so that the UI does not flicker;
// everyone else goes to the login page, which returns them here afterwards.
export const authGuard: CanActivateFn = (_route, state) => {
  const auth = inject(AuthService);
  const queryParams = state.url && state.url !== '/' ? { returnUrl: state.url } : {};
  const login = inject(Router).createUrlTree(['/login'], { queryParams });
  if (!auth.isLoggedIn()) return login;
  // Loading also finds out that the session has ended, which signs the user out.
  return auth.loadPermissions().pipe(map(() => auth.isLoggedIn() || login));
};

// Keeps signed-in users off the login page.
export const guestGuard: CanActivateFn = () => {
  return !inject(AuthService).isLoggedIn() || inject(Router).createUrlTree(['/']);
};
