import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { formatContact } from './contact.format';
import { ContactService } from './contact.service';
import type { Contact } from './contact.types';

export interface DeleteContactDialogData {
  contact: Contact;
}

// Asks before deleting a contact. Closes with `true` once deleted.
@Component({
  selector: 'app-delete-contact-dialog',
  imports: [MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>Видалити контакт</h2>
    <mat-dialog-content>
      @if (error()) {
        <app-alert severity="error" style="margin-bottom: 16px">{{ error() }}</app-alert>
      }
      <p>
        Контакт <strong>{{ value }}</strong>
        @if (contact.relative_name) {
          ({{ contact.relative_name }})
        }
        буде видалено назавжди.
      </p>
    </mat-dialog-content>
    <mat-dialog-actions align="end">
      <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
      <button mat-flat-button class="danger" type="button" [disabled]="loading()" (click)="submit()">
        {{ loading() ? 'Видалення…' : 'Видалити' }}
      </button>
    </mat-dialog-actions>
  `,
  styles: `
    p { overflow-wrap: anywhere; }
  `,
})
export class DeleteContactDialog {
  protected readonly contact = inject<DeleteContactDialogData>(MAT_DIALOG_DATA).contact;
  protected readonly value = formatContact(this.contact.type, this.contact.value);
  protected readonly dialogRef = inject<MatDialogRef<DeleteContactDialog, boolean>>(MatDialogRef);
  private readonly contacts = inject(ContactService);

  protected readonly loading = signal(false);
  protected readonly error = signal('');

  protected submit(): void {
    this.error.set('');
    this.setLoading(true);
    this.contacts.delete(this.contact.id).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося видалити контакт'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
