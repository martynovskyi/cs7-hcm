import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { RoleService } from './role.service';
import type { Role } from './role.types';

export interface DeleteRoleDialogData {
  role: Role;
}

// Asks before deleting a role. Closes with `true` once deleted.
@Component({
  selector: 'app-delete-role-dialog',
  imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>Видалити роль</h2>
    <mat-dialog-content>
      @if (error()) {
        <app-alert severity="error" style="margin-bottom: 16px">{{ error() }}</app-alert>
      }
      <p>Роль <strong>{{ role.name }}</strong> буде видалено назавжди.</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
      <button mat-flat-button class="danger" type="button" [disabled]="loading()" (click)="submit()">
        {{ loading() ? 'Видалення…' : 'Видалити' }}
      </button>
    </mat-dialog-actions>
  `,
})
export class DeleteRoleDialog {
  protected readonly role = inject<DeleteRoleDialogData>(MAT_DIALOG_DATA).role;
  protected readonly dialogRef = inject<MatDialogRef<DeleteRoleDialog, boolean>>(MatDialogRef);
  private readonly roles = inject(RoleService);

  protected readonly loading = signal(false);
  protected readonly error = signal('');

  protected submit(): void {
    this.error.set('');
    this.setLoading(true);
    this.roles.delete(this.role.id).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося видалити роль'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
