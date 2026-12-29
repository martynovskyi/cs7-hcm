import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatDivider } from '@angular/material/divider';
import { MatIcon } from '@angular/material/icon';
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { MatToolbar } from '@angular/material/toolbar';
import { ChangePasswordDialog } from '@/features/iam/account/change-password-dialog';
import { APP_VERSION } from '@/shared/app-version';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { NAV_ITEMS } from './nav-items';
import { SETTINGS_GROUPS, firstAllowedSection } from './sections';

@Component({
  selector: 'app-top-bar',
  imports: [
    RouterLink,
    RouterLinkActive,
    MatToolbar,
    MatButton,
    MatIconButton,
    MatIcon,
    MatMenu,
    MatMenuItem,
    MatMenuTrigger,
    MatDivider,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './top-bar.html',
  styleUrl: './top-bar.scss',
})
export class TopBar {
  readonly isMobile = input(false);
  readonly menuClick = output<void>();

  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  protected readonly version = APP_VERSION;
  protected readonly username = computed(() => this.auth.user()?.login ?? '');
  protected readonly canOpenSettings = computed(
    () => !!firstAllowedSection(SETTINGS_GROUPS, (p) => this.auth.hasPermission(p)),
  );
  protected readonly navItems = computed(() =>
    NAV_ITEMS.map((item) => ({ ...item, enabled: item.permissions.some((p) => this.auth.hasPermission(p)) })),
  );

  protected changePassword(): void {
    this.dialog
      .open<ChangePasswordDialog, unknown, boolean>(ChangePasswordDialog, FORM_DIALOG)
      .afterClosed()
      .subscribe((changed) => {
        if (changed) this.auth.logout();
      });
  }

  protected logout(): void {
    this.auth.logout();
  }
}
