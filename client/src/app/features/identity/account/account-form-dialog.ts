import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { AccountService } from './account.service';
import type { EditableAccount } from './account.types';

export interface AccountFormDialogData {
  // Edit this account; omit to create a new one.
  account?: EditableAccount | null;
  // Editing the signed-in user's own profile (PATCH /accounts/me).
  self?: boolean;
}

const emptyToUndefined = (value: string): string | undefined => value || undefined;

// Create-or-edit account dialog. Closes with `true` once saved.
@Component({
  selector: 'app-account-form-dialog',
  imports: [ReactiveFormsModule, MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, MatFormField, MatInput, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './account-form-dialog.html',
})
export class AccountFormDialog {
  private readonly data = inject<AccountFormDialogData | null>(MAT_DIALOG_DATA, { optional: true }) ?? {};
  protected readonly dialogRef = inject<MatDialogRef<AccountFormDialog, boolean>>(MatDialogRef);
  private readonly accounts = inject(AccountService);
  private readonly account = this.data.account ?? null;

  protected readonly isEdit = this.account !== null;
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly form = inject(NonNullableFormBuilder).group({
    login: [{ value: this.account?.login ?? '', disabled: this.isEdit }],
    password: [''],
    email: [this.account?.email ?? ''],
    name: [this.account?.name ?? ''],
    surname: [this.account?.surname ?? ''],
  });

  protected submit(): void {
    if (this.loading()) return;
    const { login, password, email, name, surname } = this.form.getRawValue();
    const details = { email: emptyToUndefined(email), name: emptyToUndefined(name), surname: emptyToUndefined(surname) };
    const request = this.account
      ? this.data.self
        ? this.accounts.updateMe(details)
        : this.accounts.update(this.account.id, details)
      : this.accounts.create({ login, password, ...details });

    this.error.set('');
    this.setLoading(true);
    request.subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(
          apiErrorMessage(err, this.isEdit ? 'Не вдалося оновити обліковий запис' : 'Не вдалося створити обліковий запис'),
        );
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
