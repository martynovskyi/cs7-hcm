import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { catchError, throwError } from 'rxjs';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { StatusChip } from '@/shared/status-chip';
import { AccountFormDialog, type AccountFormDialogData } from './account-form-dialog';
import { AccountService } from './account.service';
import type { AccountDetailData } from './account.types';
import { DeactivateAccountDialog, type DeactivateAccountDialogData } from './deactivate-account-dialog';
import { EditRolesDialog, type EditRolesDialogData } from './edit-roles-dialog';
import { ResetPasswordDialog, type ResetPasswordDialogData } from './reset-password-dialog';

export function formatDateTime(value: string): string {
  return new Date(value).toLocaleString('uk-UA');
}

// Shows one account (/accounts/:id) or the signed-in user's own profile (/me, no id).
@Component({
  selector: 'app-account-detail',
  imports: [RouterLink, MatButton, MatIcon, Alert, StatusChip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './account-detail.html',
  styleUrl: './account-detail.scss',
})
export class AccountDetail {
  // Route param, bound via withComponentInputBinding; absent on /me.
  readonly id = input<string>();

  private readonly accounts = inject(AccountService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private readonly reloadCounter = signal(0);

  protected readonly accountId = computed(() => {
    const id = this.id();
    return id != null ? Number(id) : undefined;
  });
  // Viewing someone by id (admin view) rather than the own profile at /me.
  protected readonly isOtherAccount = computed(() => this.accountId() !== undefined);
  protected readonly canUpdate = computed(() => this.auth.hasPermission('account:update'));
  // The dialog offers the list of roles, which needs its own permission.
  protected readonly canEditRoles = computed(() => this.canUpdate() && this.auth.hasPermission('role:read'));
  protected readonly isSelf = computed(() => {
    const id = this.accountId();
    return id != null && this.auth.user()?.id === id;
  });

  protected readonly account = rxResource({
    params: () => ({ id: this.accountId(), reload: this.reloadCounter() }),
    stream: ({ params }) =>
      (params.id != null ? this.accounts.get(params.id) : this.accounts.getMe()).pipe(
        catchError((err: unknown) =>
          throwError(
            () =>
              new Error(
                err instanceof HttpErrorResponse && err.status === 404
                  ? 'Обліковий запис не знайдено'
                  : 'Не вдалося завантажити обліковий запис',
              ),
          ),
        ),
      ),
  });
  protected readonly data = computed<AccountDetailData | undefined>(() =>
    this.account.hasValue() ? this.account.value() : undefined,
  );

  protected readonly notice = signal('');
  protected readonly statusError = signal('');
  protected readonly statusLoading = signal(false);

  protected readonly formatDateTime = formatDateTime;

  protected edit(account: AccountDetailData): void {
    this.notice.set('');
    const data: AccountFormDialogData = {
      account: { id: account.id, login: account.login, email: account.email, name: account.name, surname: account.surname },
      self: this.accountId() == null,
    };
    this.dialog
      .open<AccountFormDialog, AccountFormDialogData, boolean>(AccountFormDialog, { ...FORM_DIALOG, data })
      .afterClosed()
      .subscribe((saved) => {
        if (!saved) return;
        this.notice.set('Обліковий запис оновлено');
        this.reloadCounter.update((n) => n + 1);
      });
  }

  protected toggleStatus(account: AccountDetailData): void {
    const id = this.accountId();
    if (id == null) return;
    this.notice.set('');
    this.statusError.set('');
    if (account.status === 'disabled') {
      this.activate(id);
      return;
    }
    this.dialog
      .open<DeactivateAccountDialog, DeactivateAccountDialogData, boolean>(DeactivateAccountDialog, {
        ...FORM_DIALOG,
        data: { accountId: id, login: account.login },
      })
      .afterClosed()
      .subscribe((deactivated) => {
        if (!deactivated) return;
        this.notice.set('Статус оновлено');
        this.account.update((a) => (a ? { ...a, status: 'disabled' } : a));
      });
  }

  protected resetPassword(): void {
    const id = this.accountId();
    if (id == null) return;
    this.notice.set('');
    this.dialog
      .open<ResetPasswordDialog, ResetPasswordDialogData, boolean>(ResetPasswordDialog, { ...FORM_DIALOG, data: { accountId: id } })
      .afterClosed()
      .subscribe((reset) => {
        if (reset) this.notice.set('Пароль оновлено');
      });
  }

  protected editRoles(account: AccountDetailData): void {
    const id = this.accountId();
    if (id == null) return;
    this.notice.set('');
    this.dialog
      .open<EditRolesDialog, EditRolesDialogData, string[]>(EditRolesDialog, {
        ...FORM_DIALOG,
        data: { accountId: id, currentRoles: account.roles },
      })
      .afterClosed()
      .subscribe((roles) => {
        if (!roles) return;
        this.notice.set('Ролі оновлено');
        this.account.update((a) => (a ? { ...a, roles } : a));
      });
  }

  private activate(id: number): void {
    this.statusLoading.set(true);
    this.accounts.setStatus(id, 'active').subscribe({
      next: (res) => {
        this.statusLoading.set(false);
        const status = res.status;
        if (status) this.account.update((a) => (a ? { ...a, status } : a));
        this.notice.set('Статус оновлено');
      },
      error: (err: unknown) => {
        this.statusLoading.set(false);
        this.statusError.set(apiErrorMessage(err, 'Не вдалося активувати обліковий запис'));
      },
    });
  }
}
