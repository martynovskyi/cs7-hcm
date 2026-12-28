import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import type { Observable } from 'rxjs';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';

export interface DeleteAbsenceDialogData {
  title: string;
  // What will be deleted, e.g. the type and the period.
  what: string;
  remove: () => Observable<unknown>;
}

// Asks before deleting days off or a vacation balance. Closes with `true` once deleted.
@Component({
  selector: 'app-delete-absence-dialog',
  imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>{{ data.title }}</h2>
    <mat-dialog-content>
      @if (error()) {
        <app-alert severity="error" style="margin-bottom: 16px">{{ error() }}</app-alert>
      }
      <p>Запис <strong>{{ data.what }}</strong> буде видалено назавжди.</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
      <button mat-flat-button class="danger" type="button" [disabled]="loading()" (click)="submit()">
        {{ loading() ? 'Видалення…' : 'Видалити' }}
      </button>
    </mat-dialog-actions>
  `,
})
export class DeleteAbsenceDialog {
  protected readonly data = inject<DeleteAbsenceDialogData>(MAT_DIALOG_DATA);
  protected readonly dialogRef = inject<MatDialogRef<DeleteAbsenceDialog, boolean>>(MatDialogRef);

  protected readonly loading = signal(false);
  protected readonly error = signal('');

  protected submit(): void {
    this.error.set('');
    this.setLoading(true);
    this.data.remove().subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося видалити запис'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
