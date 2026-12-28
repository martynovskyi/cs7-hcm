import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { Alert } from '@/shared/alert';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { formatDate } from '@/shared/format-date';
import { DeleteAbsenceDialog, type DeleteAbsenceDialogData } from './delete-absence-dialog';
import { AbsenceFormDialog, type AbsenceFormDialogData } from './absence-form-dialog';
import { AbsenceService } from './absence.service';
import { daysLabel, absenceTypeLabel, type AbsenceOverview, type Absence, type VacationBalance } from './absence.types';
import { VacationBalanceFormDialog, type VacationBalanceFormDialogData } from './vacation-balance-form-dialog';

// Unused vacation and absences of one employment: two sections of the employee profile.
@Component({
  selector: 'app-employee-absences',
  imports: [MatTableModule, MatIcon, MatButton, MatIconButton, MatProgressSpinner, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './employee-absences.html',
  styleUrl: './employee-absences.scss',
})
export class EmployeeAbsences {
  readonly employmentId = input.required<number>();

  private readonly absences = inject(AbsenceService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);

  protected readonly balanceColumns = ['period', 'days', 'actions'];
  protected readonly absenceColumns = ['type', 'period', 'days', 'actions'];
  protected readonly canCreate = computed(() => this.auth.hasPermission('absence:create'));
  protected readonly canUpdate = computed(() => this.auth.hasPermission('absence:update'));
  protected readonly canDelete = computed(() => this.auth.hasPermission('absence:delete'));

  protected readonly overview = rxResource({
    params: () => ({ id: this.employmentId(), version: this.absences.changed() }),
    stream: ({ params }) => this.absences.overview(params.id),
  });
  // Stays on the screen while it reloads after a change, but not for another employment.
  protected readonly data = linkedSignal<
    { id: number; loaded: AbsenceOverview | undefined },
    AbsenceOverview | undefined
  >({
    source: () => ({
      id: this.employmentId(),
      loaded: this.overview.hasValue() ? this.overview.value() : undefined,
    }),
    computation: ({ id, loaded }, previous) => loaded ?? (previous?.source.id === id ? previous.value : undefined),
  });
  protected readonly unusedDays = computed(() => this.data()?.balances.reduce((sum, b) => sum + b.days, 0) ?? 0);

  protected readonly daysLabel = daysLabel;
  protected readonly typeLabel = absenceTypeLabel;

  protected period({ start_date, end_date }: { start_date: string; end_date: string }): string {
    return start_date === end_date ? formatDate(start_date) : `${formatDate(start_date)} – ${formatDate(end_date)}`;
  }

  protected editAbsence(absence?: Absence): void {
    this.dialog.open<AbsenceFormDialog, AbsenceFormDialogData>(AbsenceFormDialog, {
      ...FORM_DIALOG,
      data: { employmentId: this.employmentId(), absence },
    });
  }

  protected editBalance(balance?: VacationBalance): void {
    this.dialog.open<VacationBalanceFormDialog, VacationBalanceFormDialogData>(VacationBalanceFormDialog, {
      ...FORM_DIALOG,
      data: { employmentId: this.employmentId(), balance },
    });
  }

  protected deleteAbsence(absence: Absence): void {
    this.confirmDelete({
      title: 'Видалити відсутність',
      what: `${absenceTypeLabel(absence.type)}, ${this.period(absence)}`,
      remove: () => this.absences.deleteAbsence(absence.id),
    });
  }

  protected deleteBalance(balance: VacationBalance): void {
    this.confirmDelete({
      title: 'Видалити залишок відпустки',
      what: `${this.period(balance)}, ${daysLabel(balance.days)}`,
      remove: () => this.absences.deleteBalance(balance.id),
    });
  }

  private confirmDelete(data: DeleteAbsenceDialogData): void {
    this.dialog.open<DeleteAbsenceDialog, DeleteAbsenceDialogData>(DeleteAbsenceDialog, { ...FORM_DIALOG, data });
  }
}
