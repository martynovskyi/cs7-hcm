import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatMenu, MatMenuContent, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { PersonService } from '@/features/people/person/person.service';
import { fullName, type PersonDetailData } from '@/features/people/person/person.types';
import { Alert } from '@/shared/alert';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { formatDate } from '@/shared/format-date';
import { DeleteEmploymentDialog, type DeleteEmploymentDialogData } from './delete-employment-dialog';
import { EMPLOYMENT_DIALOG, EmploymentFormDialog, type EmploymentFormDialogData } from './employment-form-dialog';
import { EmploymentService } from './employment.service';
import { employmentStatusLabel, positionNames, positionPeriod, type Employment } from './employment.types';

// Employment history of one person (/people/:id/employments).
@Component({
  selector: 'app-person-employments',
  imports: [
    RouterLink,
    MatTableModule,
    MatIcon,
    MatButton,
    MatIconButton,
    MatMenu,
    MatMenuContent,
    MatMenuItem,
    MatMenuTrigger,
    MatProgressSpinner,
    Alert,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './person-employments.html',
  styleUrl: './employments.scss',
})
export class PersonEmployments {
  // Route param, bound via withComponentInputBinding.
  readonly id = input.required<string>();

  private readonly people = inject(PersonService);
  private readonly employments = inject(EmploymentService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);

  protected readonly columns = ['position', 'start_date', 'end_date', 'status', 'actions'];
  protected readonly canCreate = computed(() => this.auth.hasPermission('employment:create'));
  protected readonly canUpdate = computed(() => this.auth.hasPermission('employment:update'));
  protected readonly canDelete = computed(() => this.auth.hasPermission('employment:delete'));

  protected readonly person = rxResource({
    params: () => ({ id: Number(this.id()) }),
    stream: ({ params }) =>
      this.people.get(params.id).pipe(
        catchError((err: unknown) =>
          throwError(
            () =>
              new Error(
                err instanceof HttpErrorResponse && err.status === 404
                  ? 'Людину не знайдено'
                  : 'Не вдалося завантажити дані',
              ),
          ),
        ),
      ),
  });
  protected readonly personData = computed<PersonDetailData | undefined>(() =>
    this.person.hasValue() ? this.person.value() : undefined,
  );

  protected readonly list = rxResource({
    params: () => ({ personId: Number(this.id()), version: this.employments.changed() }),
    stream: ({ params }) => this.employments.listByPerson(params.personId),
  });
  protected readonly rows = computed<Employment[]>(() => (this.list.hasValue() ? this.list.value() : []));

  protected readonly fullName = fullName;
  protected readonly statusLabel = employmentStatusLabel;
  protected readonly positionNames = positionNames;
  protected readonly positionPeriod = positionPeriod;
  protected readonly formatDate = formatDate;

  protected hire(person: PersonDetailData): void {
    this.openForm({ person });
  }

  protected edit(employment: Employment): void {
    this.openForm({ employment });
  }

  protected delete(employment: Employment): void {
    this.dialog.open<DeleteEmploymentDialog, DeleteEmploymentDialogData>(DeleteEmploymentDialog, {
      ...FORM_DIALOG,
      data: { employment },
    });
  }

  private openForm(data: EmploymentFormDialogData): void {
    this.dialog.open<EmploymentFormDialog, EmploymentFormDialogData>(EmploymentFormDialog, {
      ...EMPLOYMENT_DIALOG,
      data,
    });
  }
}
