import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { Router, RouterLink } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { fullName } from '@/features/people/person/person.types';
import { Alert } from '@/shared/alert';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { formatDate } from '@/shared/format-date';
import { EmployeeAbsences } from '../absence/employee-absences';
import { DeleteEmploymentDialog, type DeleteEmploymentDialogData } from './delete-employment-dialog';
import { EMPLOYMENT_DIALOG, EmploymentFormDialog, type EmploymentFormDialogData } from './employment-form-dialog';
import { EmploymentService } from './employment.service';
import { employmentStatusLabel, positionNames, positionPeriod, type Employment } from './employment.types';

// Everything about one employment (/hr/employees/:id). The person is changed in «Люди».
@Component({
  selector: 'app-employee-profile',
  imports: [RouterLink, MatTableModule, MatIcon, MatButton, MatProgressSpinner, Alert, EmployeeAbsences],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './employee-profile.html',
  styleUrl: './employee-profile.scss',
})
export class EmployeeProfile {
  // Id of the employment: a route param, bound via withComponentInputBinding.
  readonly id = input.required<string>();

  private readonly employments = inject(EmploymentService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);

  protected readonly otherColumns = ['position', 'start_date', 'end_date', 'status'];
  protected readonly canSeePerson = computed(() => this.auth.hasPermission('person:read'));
  protected readonly canUpdate = computed(() => this.auth.hasPermission('employment:update'));
  protected readonly canDelete = computed(() => this.auth.hasPermission('employment:delete'));
  protected readonly canSeeAbsences = computed(() => this.auth.hasPermission('absence:read'));

  protected readonly employment = rxResource({
    params: () => Number(this.id()),
    stream: ({ params: id }) =>
      this.employments.get(id).pipe(
        catchError((err: unknown) =>
          throwError(
            () =>
              new Error(
                err instanceof HttpErrorResponse && err.status === 404
                  ? 'Працевлаштування не знайдено'
                  : 'Не вдалося завантажити дані',
              ),
          ),
        ),
      ),
  });
  protected readonly data = computed<Employment | undefined>(() =>
    this.employment.hasValue() ? this.employment.value() : undefined,
  );
  private readonly personId = computed(() => this.data()?.person.id);

  protected readonly history = rxResource({
    params: () => this.personId(),
    stream: ({ params: id }) => this.employments.listByPerson(id),
  });
  protected readonly others = computed<Employment[]>(() =>
    this.history.hasValue() ? this.history.value().filter((e) => e.id !== this.data()?.id) : [],
  );

  protected readonly fullName = fullName;
  protected readonly positionNames = positionNames;
  protected readonly positionPeriod = positionPeriod;
  protected readonly statusLabel = employmentStatusLabel;
  protected readonly formatDate = formatDate;

  protected edit(employment: Employment): void {
    this.dialog
      .open<EmploymentFormDialog, EmploymentFormDialogData, boolean>(EmploymentFormDialog, {
        ...EMPLOYMENT_DIALOG,
        data: { employment },
      })
      .afterClosed()
      .subscribe((saved) => {
        if (saved) this.employment.reload();
      });
  }

  protected delete(employment: Employment): void {
    this.dialog
      .open<DeleteEmploymentDialog, DeleteEmploymentDialogData, boolean>(DeleteEmploymentDialog, {
        ...FORM_DIALOG,
        data: { employment },
      })
      .afterClosed()
      .subscribe((deleted) => {
        if (deleted) void this.router.navigate(['/hr/employees']);
      });
  }
}
