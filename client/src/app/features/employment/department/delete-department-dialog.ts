import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { DepartmentService } from './department.service';
import type { Department } from './department.types';

export interface DeleteDepartmentDialogData {
  department: Department;
}

// Asks before deleting a department. Closes with `true` once deleted.
@Component({
  selector: 'app-delete-department-dialog',
  imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>Видалити підрозділ</h2>
    <mat-dialog-content>
      @if (error()) {
        <app-alert severity="error" style="margin-bottom: 16px">{{ error() }}</app-alert>
      }
      <p>Підрозділ <strong>{{ department.name }}</strong> буде видалено назавжди.</p>
      <p class="helper-text">Якщо підрозділ більше не працює, зробіть його неактивним: він залишиться в наявних працевлаштуваннях.</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
      <button mat-flat-button class="danger" type="button" [disabled]="loading()" (click)="submit()">
        {{ loading() ? 'Видалення…' : 'Видалити' }}
      </button>
    </mat-dialog-actions>
  `,
})
export class DeleteDepartmentDialog {
  protected readonly department = inject<DeleteDepartmentDialogData>(MAT_DIALOG_DATA).department;
  protected readonly dialogRef = inject<MatDialogRef<DeleteDepartmentDialog, boolean>>(MatDialogRef);
  private readonly departments = inject(DepartmentService);

  protected readonly loading = signal(false);
  protected readonly error = signal('');

  protected submit(): void {
    this.error.set('');
    this.setLoading(true);
    this.departments.delete(this.department.id).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося видалити підрозділ'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
