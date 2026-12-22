import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatCheckbox } from '@angular/material/checkbox';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { AccountService } from './account.service';
import type { Role } from './account.types';

export interface EditRolesDialogData {
  accountId: number;
  currentRoles: string[];
}

// Picks the account's roles from the full role list. Closes with the saved role names.
@Component({
  selector: 'app-edit-roles-dialog',
  imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, MatCheckbox, MatProgressSpinner, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './edit-roles-dialog.html',
  styles: `
    .roles { display: flex; flex-direction: column; }
    .spinner { display: flex; justify-content: center; padding: 16px 0; }
  `,
})
export class EditRolesDialog {
  private readonly data = inject<EditRolesDialogData>(MAT_DIALOG_DATA);
  protected readonly dialogRef = inject<MatDialogRef<EditRolesDialog, string[]>>(MatDialogRef);
  private readonly accounts = inject(AccountService);

  protected readonly roles = signal<Role[]>([]);
  protected readonly selectedIds = signal<ReadonlySet<number>>(new Set());
  protected readonly loadingRoles = signal(true);
  protected readonly saving = signal(false);
  protected readonly error = signal('');

  constructor() {
    this.accounts.listRoles().subscribe({
      next: (roles) => {
        this.roles.set(roles);
        this.selectedIds.set(new Set(roles.filter((r) => this.data.currentRoles.includes(r.name)).map((r) => r.id)));
        this.loadingRoles.set(false);
      },
      error: () => {
        this.error.set('Не вдалося завантажити список ролей');
        this.loadingRoles.set(false);
      },
    });
  }

  protected toggle(roleId: number): void {
    this.selectedIds.update((prev) => {
      const next = new Set(prev);
      if (next.has(roleId)) next.delete(roleId);
      else next.add(roleId);
      return next;
    });
  }

  protected submit(): void {
    if (this.saving()) return;
    this.error.set('');
    this.setSaving(true);
    this.accounts.setRoles(this.data.accountId, [...this.selectedIds()]).subscribe({
      next: (res) => {
        this.setSaving(false);
        this.dialogRef.close(res.roles ?? []);
      },
      error: (err: unknown) => {
        this.setSaving(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося оновити ролі'));
      },
    });
  }

  private setSaving(saving: boolean): void {
    this.saving.set(saving);
    this.dialogRef.disableClose = saving;
  }
}
