import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatMenu, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { DateField } from '@/shared/date-field';
import { AbsenceService } from './absence.service';
import type { VacationBalance } from './absence.types';

// Offered in the year menu, the current one included. Other periods are entered as dates.
const YEARS = 10;

export interface VacationBalanceFormDialogData {
  employmentId: number;
  // Edit this one; omit to add one.
  balance?: VacationBalance;
}

// Adds or edits the unused vacation days of an employee for a period. Closes with `true` once saved.
@Component({
  selector: 'app-vacation-balance-form-dialog',
  imports: [
    ReactiveFormsModule,
    MatDialogTitle,
    MatDialogContent,
    MatDialogActions,
    MatButton,
    MatFormField,
    MatIcon,
    MatInput,
    MatMenu,
    MatMenuItem,
    MatMenuTrigger,
    Alert,
    DateField,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>{{ balance ? 'Редагувати залишок' : 'Новий залишок відпустки' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
      <mat-dialog-content>
        @if (error()) {
          <app-alert severity="error" style="margin-bottom: 16px">{{ error() }}</app-alert>
        }
        <table class="attr-table">
          <tbody>
            <tr>
              <th scope="row">Календарний рік</th>
              <td>
                <button mat-stroked-button type="button" [matMenuTriggerFor]="yearMenu">
                  Обрати рік
                  <mat-icon iconPositionEnd>arrow_drop_down</mat-icon>
                </button>
                <mat-menu #yearMenu="matMenu">
                  @for (year of years; track year) {
                    <button mat-menu-item type="button" (click)="fillYear(year)">{{ year }}</button>
                  }
                </mat-menu>
              </td>
            </tr>
            <tr>
              <th scope="row">Початок періоду</th>
              <td>
                <app-date-field formControlName="startDate" label="Початок періоду" required />
              </td>
            </tr>
            <tr>
              <th scope="row">Кінець періоду</th>
              <td>
                <app-date-field formControlName="endDate" label="Кінець періоду" required />
              </td>
            </tr>
            <tr>
              <th scope="row">Невикористано днів</th>
              <td>
                <mat-form-field class="compact-field">
                  <input matInput formControlName="days" type="number" aria-label="Невикористано днів" min="0" max="366" step="1" required />
                </mat-form-field>
              </td>
            </tr>
          </tbody>
        </table>
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
        <button mat-flat-button type="submit" [disabled]="loading()">{{ balance ? 'Зберегти' : 'Додати' }}</button>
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
export class VacationBalanceFormDialog {
  private readonly data = inject<VacationBalanceFormDialogData>(MAT_DIALOG_DATA);
  protected readonly balance = this.data.balance;
  protected readonly dialogRef = inject<MatDialogRef<VacationBalanceFormDialog, boolean>>(MatDialogRef);
  private readonly absences = inject(AbsenceService);

  protected readonly years = Array.from({ length: YEARS }, (_, i) => new Date().getFullYear() - i);
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly form = inject(NonNullableFormBuilder).group({
    startDate: [this.balance?.start_date ?? ''],
    endDate: [this.balance?.end_date ?? ''],
    days: [this.balance?.days ?? null],
  });

  protected fillYear(year: number): void {
    this.form.patchValue({ startDate: `${year}-01-01`, endDate: `${year}-12-31` });
  }

  protected submit(): void {
    if (this.loading()) return;
    const { startDate, endDate, days } = this.form.getRawValue();
    const { startDate: start, endDate: end } = this.form.controls;
    if (start.hasError('date') || end.hasError('date')) {
      this.error.set('Некоректна дата');
      return;
    }
    // The server cannot read a fraction and would only answer that the request is invalid.
    if (days !== null && !Number.isInteger(days)) {
      this.error.set('Кількість днів має бути цілим числом');
      return;
    }
    const body = { start_date: startDate || null, end_date: endDate || null, days };
    this.error.set('');
    this.setLoading(true);
    (this.balance
      ? this.absences.updateBalance(this.balance.id, body)
      : this.absences.createBalance(this.data.employmentId, body)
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
