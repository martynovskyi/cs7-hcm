import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { PositionService } from './position.service';
import type { Position } from './position.types';

export interface DeletePositionDialogData {
  position: Position;
}

// Asks before deleting a position. Closes with `true` once deleted.
@Component({
  selector: 'app-delete-position-dialog',
  imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>Видалити посаду</h2>
    <mat-dialog-content>
      @if (error()) {
        <app-alert severity="error" style="margin-bottom: 16px">{{ error() }}</app-alert>
      }
      <p>Посаду <strong>{{ position.name }}</strong> буде видалено назавжди.</p>
      <p class="helper-text">Якщо посада більше не потрібна, зробіть її неактивною: вона залишиться в наявних працевлаштуваннях.</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
      <button mat-flat-button class="danger" type="button" [disabled]="loading()" (click)="submit()">
        {{ loading() ? 'Видалення…' : 'Видалити' }}
      </button>
    </mat-dialog-actions>
  `,
})
export class DeletePositionDialog {
  protected readonly position = inject<DeletePositionDialogData>(MAT_DIALOG_DATA).position;
  protected readonly dialogRef = inject<MatDialogRef<DeletePositionDialog, boolean>>(MatDialogRef);
  private readonly positions = inject(PositionService);

  protected readonly loading = signal(false);
  protected readonly error = signal('');

  protected submit(): void {
    this.error.set('');
    this.setLoading(true);
    this.positions.delete(this.position.id).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося видалити посаду'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
