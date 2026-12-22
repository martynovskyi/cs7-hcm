import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { toSignal } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField } from '@angular/material/form-field';
import type { ErrorStateMatcher } from '@angular/material/core';
import { MatInput } from '@angular/material/input';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { AccountService } from './account.service';

export interface ChangePasswordDialogData {
  // The generated password must be replaced: the dialog can only be left by changing it or logging out.
  forced?: boolean;
}

// Signed-in user changes their own password. Closes with `true` once changed — the caller
// logs out, since the server revokes the user's sessions.
@Component({
  selector: 'app-change-password-dialog',
  imports: [ReactiveFormsModule, MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, MatFormField, MatInput, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './change-password-dialog.html',
})
export class ChangePasswordDialog {
  protected readonly dialogRef = inject<MatDialogRef<ChangePasswordDialog, boolean>>(MatDialogRef);
  private readonly accounts = inject(AccountService);
  protected readonly forced = inject<ChangePasswordDialogData | null>(MAT_DIALOG_DATA)?.forced ?? false;

  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly form = inject(NonNullableFormBuilder).group({ currentPassword: [''], password: [''], confirmPassword: [''] });
  private readonly values = toSignal(this.form.valueChanges, { initialValue: this.form.getRawValue() });

  // Marks the confirm field invalid (red outline, aria-invalid) while it differs from the new password.
  protected readonly mismatchMatcher: ErrorStateMatcher = { isErrorState: () => this.mismatch() };

  protected mismatch(): boolean {
    const { password, confirmPassword } = this.values();
    return !!confirmPassword && password !== confirmPassword;
  }

  protected submit(): void {
    if (this.loading()) return;
    const { currentPassword, password, confirmPassword } = this.form.getRawValue();
    if (password !== confirmPassword) {
      this.error.set('Паролі не збігаються');
      return;
    }
    this.error.set('');
    this.setLoading(true);
    this.accounts.changeMyPassword(currentPassword, password).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося змінити пароль'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading || this.forced;
  }
}
