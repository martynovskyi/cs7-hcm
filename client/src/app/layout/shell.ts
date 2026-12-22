import { BreakpointObserver } from '@angular/cdk/layout';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatListItem, MatNavList } from '@angular/material/list';
import { MatSidenav, MatSidenavContainer, MatSidenavContent } from '@angular/material/sidenav';
import { Router, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';
import { APP_VERSION } from '@/shared/app-version';
import { AuthService } from '@/shared/auth.service';
import { NAV_ITEMS } from './nav-items';
import { TopBar } from './top-bar';

// Signed-in layout: top bar, mobile navigation drawer and the routed page.
@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, TopBar, MatSidenavContainer, MatSidenav, MatSidenavContent, MatNavList, MatListItem],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './shell.html',
  styleUrl: './shell.scss',
})
export class Shell {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  protected readonly version = APP_VERSION;
  // Same breakpoint as MUI's theme.breakpoints.down('md') in the React version.
  protected readonly isMobile = toSignal(
    inject(BreakpointObserver)
      .observe('(max-width: 899.98px)')
      .pipe(map((state) => state.matches)),
    { initialValue: false },
  );
  protected readonly drawerOpen = signal(false);
  protected readonly navItems = computed(() => {
    const permissions = this.auth.user()?.permissions ?? [];
    return NAV_ITEMS.map((item) => ({ ...item, enabled: permissions.includes(item.permission) }));
  });

  protected navigateFromDrawer(path: string): void {
    this.drawerOpen.set(false);
    void this.router.navigateByUrl(path);
  }
}
