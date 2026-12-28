import { BreakpointObserver } from '@angular/cdk/layout';
import { ChangeDetectionStrategy, Component, afterNextRender, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatDialog } from '@angular/material/dialog';
import { MatListItem, MatNavList } from '@angular/material/list';
import { MatSidenav, MatSidenavContainer, MatSidenavContent } from '@angular/material/sidenav';
import { Router, RouterOutlet } from '@angular/router';
import { map } from 'rxjs';
import { ChangePasswordDialog, type ChangePasswordDialogData } from '@/features/iam/account/change-password-dialog';
import { APP_VERSION } from '@/shared/app-version';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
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
  private readonly dialog = inject(MatDialog);
  protected readonly version = APP_VERSION;
  // Same breakpoint as MUI's theme.breakpoints.down('md') in the React version.
  protected readonly isMobile = toSignal(
    inject(BreakpointObserver)
      .observe('(max-width: 899.98px)')
      .pipe(map((state) => state.matches)),
    { initialValue: false },
  );
  protected readonly drawerOpen = signal(false);
  // Set by `data: { fullWidth: true }` of the page's route.
  protected readonly fullWidth = signal(false);
  protected readonly navItems = computed(() =>
    NAV_ITEMS.map((item) => ({ ...item, enabled: item.permissions.some((p) => this.auth.hasPermission(p)) })),
  );

  constructor() {
    if (this.auth.user()?.mustChangePassword) afterNextRender(() => this.forcePasswordChange());
  }

  // Either way out ends the session: the server revokes it on success, and "Вийти" logs out.
  private forcePasswordChange(): void {
    this.dialog
      .open<ChangePasswordDialog, ChangePasswordDialogData, boolean>(ChangePasswordDialog, {
        ...FORM_DIALOG,
        disableClose: true,
        data: { forced: true },
      })
      .afterClosed()
      .subscribe(() => this.auth.logout());
  }

  protected navigateFromDrawer(path: string): void {
    this.drawerOpen.set(false);
    void this.router.navigateByUrl(path);
  }
}
