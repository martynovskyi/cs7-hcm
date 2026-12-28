import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { fullName } from '@/features/people/person/person.types';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { EmploymentService } from './employment.service';
import { positionNames, type Employment } from './employment.types';

export interface DeleteEmploymentDialogData {
  employment: Employment;
}

// Asks before deleting an employment. Closes with `true` once deleted.
@Component({
  selector: 'app-delete-employment-dialog',
  imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>Видалити працевлаштування</h2>
    <mat-dialog-content>
      @if (error()) {
        <app-alert severity="error" style="margin-bottom: 16px">{{ error() }}</app-alert>
      }
      <p>
        Запис про роботу <strong>{{ name }}</strong> ({{ positions }}) буде видалено назавжди. Щоб звільнити людину, натомість вкажіть дату звільнення.
      </p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
      <button mat-flat-button class="danger" type="button" [disabled]="loading()" (click)="submit()">
        {{ loading() ? 'Видалення…' : 'Видалити' }}
      </button>
    </mat-dialog-actions>
  `,
})
export class DeleteEmploymentDialog {
  protected readonly employment = inject<DeleteEmploymentDialogData>(MAT_DIALOG_DATA).employment;
  protected readonly dialogRef = inject<MatDialogRef<DeleteEmploymentDialog, boolean>>(MatDialogRef);
  private readonly employments = inject(EmploymentService);

  protected readonly positions = positionNames(this.employment);
  protected readonly name = fullName(this.employment.person);
  protected readonly loading = signal(false);
  protected readonly error = signal('');

  protected submit(): void {
    this.error.set('');
    this.setLoading(true);
    this.employments.delete(this.employment.id).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося видалити працевлаштування'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
