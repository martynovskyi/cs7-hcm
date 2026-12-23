import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { PersonService } from './person.service';
import { fullName, type Person } from './person.types';

export interface DeletePersonDialogData {
  person: Person;
}

// Asks before deleting a person. Closes with `true` once deleted.
@Component({
  selector: 'app-delete-person-dialog',
  imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>Видалити людину</h2>
    <mat-dialog-content>
      @if (error()) {
        <app-alert severity="error" style="margin-bottom: 16px">{{ error() }}</app-alert>
      }
      <p>Усі дані про людину <strong>{{ name }}</strong> буде видалено назавжди.</p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
      <button mat-flat-button class="danger" type="button" [disabled]="loading()" (click)="submit()">
        {{ loading() ? 'Видалення…' : 'Видалити' }}
      </button>
    </mat-dialog-actions>
  `,
})
export class DeletePersonDialog {
  private readonly person = inject<DeletePersonDialogData>(MAT_DIALOG_DATA).person;
  protected readonly dialogRef = inject<MatDialogRef<DeletePersonDialog, boolean>>(MatDialogRef);
  private readonly people = inject(PersonService);

  protected readonly name = fullName(this.person);
  protected readonly loading = signal(false);
  protected readonly error = signal('');

  protected submit(): void {
    this.error.set('');
    this.setLoading(true);
    this.people.delete(this.person.id).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося видалити людину'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
