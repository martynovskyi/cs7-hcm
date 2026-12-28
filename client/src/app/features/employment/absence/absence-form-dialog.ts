import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatOption, MatSelect } from '@angular/material/select';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { AbsenceService } from './absence.service';
import { ABSENCE_TYPES, calendarDays, type Absence, type AbsenceType } from './absence.types';

export interface AbsenceFormDialogData {
  employmentId: number;
  // Edit this one; omit to add one.
  absence?: Absence;
}

// Adds or edits days off of an employee. Closes with `true` once saved.
@Component({
  selector: 'app-absence-form-dialog',
  imports: [
    ReactiveFormsModule,
    MatDialogTitle,
    MatDialogContent,
    MatDialogActions,
    MatButton,
    MatFormField,
    MatInput,
    MatSelect,
    MatOption,
    Alert,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>{{ absence ? 'Редагувати відсутність' : 'Нова відсутність' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit(startDate.validity.badInput || endDate.validity.badInput)" novalidate>
      <mat-dialog-content>
        @if (error()) {
          <app-alert severity="error" style="margin-bottom: 16px">{{ error() }}</app-alert>
        }
        <table class="attr-table">
          <tbody>
            <tr>
              <th scope="row">Вид</th>
              <td>
                <mat-form-field class="compact-field">
                  <mat-select formControlName="type" aria-label="Вид">
                    @for (t of types; track t.value) {
                      <mat-option [value]="t.value">{{ t.label }}</mat-option>
                    }
                  </mat-select>
                </mat-form-field>
              </td>
            </tr>
            <tr>
              <th scope="row">Перший день</th>
              <td>
                <mat-form-field class="compact-field">
                  <input matInput #startDate formControlName="startDate" type="date" aria-label="Перший день" min="1900-01-01" required />
                </mat-form-field>
              </td>
            </tr>
            <tr>
              <th scope="row">Останній день</th>
              <td>
                <mat-form-field class="compact-field">
                  <input matInput #endDate formControlName="endDate" type="date" aria-label="Останній день" min="1900-01-01" required />
                </mat-form-field>
              </td>
            </tr>
            <tr>
              <th scope="row">Днів</th>
              <td>
                <mat-form-field class="compact-field">
                  <input matInput formControlName="days" type="number" aria-label="Днів" min="1" step="1" required />
                </mat-form-field>
                <p class="helper-text">Календарні дні за період. Зменште, якщо на нього припадають святкові дні.</p>
              </td>
            </tr>
          </tbody>
        </table>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
        <button mat-flat-button type="submit" [disabled]="loading()">{{ absence ? 'Зберегти' : 'Додати' }}</button>
      </mat-dialog-actions>
    </form>
  `,
  styles: `
    @media (max-width: 599.98px) {
      .attr-table th, .attr-table td { display: block; width: auto; }
      .attr-table th { padding-bottom: 0; border-bottom: 0; }
    }
  `,
})
export class AbsenceFormDialog {
  private readonly data = inject<AbsenceFormDialogData>(MAT_DIALOG_DATA);
  protected readonly absence = this.data.absence;
  protected readonly dialogRef = inject<MatDialogRef<AbsenceFormDialog, boolean>>(MatDialogRef);
  private readonly absences = inject(AbsenceService);

  protected readonly types = ABSENCE_TYPES;
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly form = inject(NonNullableFormBuilder).group({
    type: [this.absence?.type ?? ('vacation' as AbsenceType)],
    startDate: [this.absence?.start_date ?? ''],
    endDate: [this.absence?.end_date ?? ''],
    days: [this.absence?.days ?? null],
  });
  private calendarDays = this.absence ? calendarDays(this.absence.start_date, this.absence.end_date) : null;

  constructor() {
    this.form.valueChanges.pipe(takeUntilDestroyed()).subscribe(() => this.suggestDays());
  }

  // Follows the dates until the user enters another number.
  private suggestDays(): void {
    const { startDate, endDate, days } = this.form.getRawValue();
    const suggested = calendarDays(startDate, endDate);
    if (suggested === null || suggested === this.calendarDays) return;
    if (days === null || days === this.calendarDays) this.form.controls.days.setValue(suggested, { emitEvent: false });
    this.calendarDays = suggested;
  }

  // The browser reports a half-typed date as an empty value.
  protected submit(dateIncomplete: boolean): void {
    if (this.loading()) return;
    const { type, startDate, endDate, days } = this.form.getRawValue();
    if (dateIncomplete) {
      this.error.set('Некоректна дата');
      return;
    }
    // The server cannot read a fraction and would only answer that the request is invalid.
    if (days !== null && !Number.isInteger(days)) {
      this.error.set('Кількість днів має бути цілим числом');
      return;
    }
    const body = { type, start_date: startDate || null, end_date: endDate || null, days };
    this.error.set('');
    this.setLoading(true);
    (this.absence
      ? this.absences.updateAbsence(this.absence.id, body)
      : this.absences.createAbsence(this.data.employmentId, body)
    ).subscribe({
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
