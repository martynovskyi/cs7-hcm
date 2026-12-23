import { inject } from '@angular/core';
import { Router, type CanActivateFn } from '@angular/router';
import { AuthService } from '@/shared/auth.service';
import { firstAllowedSection } from './settings-sections';

// Sends /settings to the first section the user may open, or home if there is none. A guard rather
// than `redirectTo`, because redirects are resolved before authGuard has loaded the permissions.
export const settingsIndexGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return inject(Router).createUrlTree([firstAllowedSection((p) => auth.hasPermission(p))?.path ?? '/']);
};
