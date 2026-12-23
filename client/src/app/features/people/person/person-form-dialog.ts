import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { PersonService } from './person.service';
import type { Person } from './person.types';

export interface PersonFormDialogData {
  // Edit this person; omit to create a new one.
  person?: Person;
}

// Create-or-edit person dialog. Closes with `true` once saved.
@Component({
  selector: 'app-person-form-dialog',
  imports: [ReactiveFormsModule, MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, MatFormField, MatInput, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './person-form-dialog.html',
})
export class PersonFormDialog {
  private readonly person = inject<PersonFormDialogData>(MAT_DIALOG_DATA).person;
  protected readonly dialogRef = inject<MatDialogRef<PersonFormDialog, boolean>>(MatDialogRef);
  private readonly people = inject(PersonService);

  protected readonly isEdit = this.person !== undefined;
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly form = inject(NonNullableFormBuilder).group({
    surname: [this.person?.surname ?? ''],
    name: [this.person?.name ?? ''],
    patronymic: [this.person?.patronymic ?? ''],
    birthDate: [this.person?.birth_date ?? ''],
  });

  // The browser reports a half-typed date as an empty value, which would silently drop it.
  protected submit(birthDateIncomplete: boolean): void {
    if (this.loading()) return;
    if (birthDateIncomplete) {
      this.error.set('Некоректна дата народження');
      return;
    }
    const { surname, name, patronymic, birthDate } = this.form.getRawValue();
    const body = { surname, name, patronymic: patronymic || null, birth_date: birthDate || null };

    this.error.set('');
    this.setLoading(true);
    (this.person ? this.people.update(this.person.id, body) : this.people.create(body)).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося зберегти дані'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
