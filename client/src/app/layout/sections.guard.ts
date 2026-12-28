import { inject } from '@angular/core';
import { Router, type CanActivateFn } from '@angular/router';
import { AuthService } from '@/shared/auth.service';
import { firstAllowedSection, type SectionGroup } from './sections';

// Sends the address of an area, e.g. /settings, to the first section the user may open, or home if there
// is none. A guard rather than `redirectTo`, because redirects are resolved before authGuard has loaded
// the permissions.
export function firstSectionGuard(groups: SectionGroup[]): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    return inject(Router).createUrlTree([firstAllowedSection(groups, (p) => auth.hasPermission(p))?.path ?? '/']);
  };
}
