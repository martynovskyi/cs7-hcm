import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField, MatLabel } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { AccountService } from './account.service';

export interface DeactivateAccountDialogData {
  accountId: number;
  login: string;
}

// Disables an account after the admin retypes its login. Closes with `true` once disabled.
@Component({
  selector: 'app-deactivate-account-dialog',
  imports: [FormsModule, MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, MatFormField, MatLabel, MatInput, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './deactivate-account-dialog.html',
})
export class DeactivateAccountDialog {
  protected readonly data = inject<DeactivateAccountDialogData>(MAT_DIALOG_DATA);
  protected readonly dialogRef = inject<MatDialogRef<DeactivateAccountDialog, boolean>>(MatDialogRef);
  private readonly accounts = inject(AccountService);

  protected readonly confirmLogin = signal('');
  protected readonly loading = signal(false);
  protected readonly error = signal('');

  protected matches(): boolean {
    return this.confirmLogin() === this.data.login;
  }

  protected submit(): void {
    if (!this.matches() || this.loading()) return;
    this.error.set('');
    this.setLoading(true);
    this.accounts.setStatus(this.data.accountId, 'disabled').subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося заблокувати обліковий запис'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
