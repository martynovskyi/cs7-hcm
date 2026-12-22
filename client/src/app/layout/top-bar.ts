import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatDivider } from '@angular/material/divider';
import { MatIcon } from '@angular/material/icon';
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { MatToolbar } from '@angular/material/toolbar';
import { AccountFormDialog } from '@/features/identity/account/account-form-dialog';
import { ChangePasswordDialog } from '@/features/identity/account/change-password-dialog';
import { APP_VERSION } from '@/shared/app-version';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { NAV_ITEMS } from './nav-items';

@Component({
  selector: 'app-top-bar',
  imports: [RouterLink, MatToolbar, MatButton, MatIconButton, MatIcon, MatMenu, MatMenuItem, MatMenuTrigger, MatDivider],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './top-bar.html',
  styleUrl: './top-bar.scss',
})
export class TopBar {
  readonly isMobile = input(false);
  readonly menuClick = output<void>();

  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  protected readonly router = inject(Router);
  protected readonly version = APP_VERSION;
  protected readonly username = computed(() => this.auth.user()?.login ?? '');
  protected readonly canWriteIdentity = computed(() => this.auth.user()?.permissions.includes('identity:write') ?? false);
  protected readonly navItems = computed(() => {
    const permissions = this.auth.user()?.permissions ?? [];
    return NAV_ITEMS.map((item) => ({ ...item, enabled: permissions.includes(item.permission) }));
  });

  protected createAccount(): void {
    this.dialog.open(AccountFormDialog, { ...FORM_DIALOG, data: {} });
  }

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
