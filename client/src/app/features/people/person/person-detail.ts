import { HttpErrorResponse } from '@angular/common/http';
import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { Router, RouterLink } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { PersonContacts } from '@/features/people/contact/person-contacts';
import { Alert } from '@/shared/alert';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { formatDate, formatDateTime } from '@/shared/format-date';
import { DeletePersonDialog, type DeletePersonDialogData } from './delete-person-dialog';
import { PersonFormDialog, type PersonFormDialogData } from './person-form-dialog';
import { PersonService } from './person.service';
import { fullName, type PersonDetailData } from './person.types';

// Shows one person (/people/:id).
@Component({
  selector: 'app-person-detail',
  imports: [RouterLink, MatButton, MatIcon, MatProgressSpinner, Alert, PersonContacts],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './person-detail.html',
  styleUrl: './person-detail.scss',
})
export class PersonDetail {
  // Route param, bound via withComponentInputBinding.
  readonly id = input.required<string>();

  private readonly people = inject(PersonService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);

  protected readonly canUpdate = computed(() => this.auth.hasPermission('person:update'));
  protected readonly canSeeEmployments = computed(() => this.auth.hasPermission('employment:read'));
  protected readonly canDelete = computed(() => this.auth.hasPermission('person:delete'));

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
  protected readonly data = computed<PersonDetailData | undefined>(() =>
    this.person.hasValue() ? this.person.value() : undefined,
  );
  protected readonly notice = signal('');

  protected readonly fullName = fullName;
  protected readonly formatDate = formatDate;
  protected readonly formatDateTime = formatDateTime;

  protected openEmployments(person: PersonDetailData): void {
    void this.router.navigate(['/people', person.id, 'employments']);
  }

  protected edit(person: PersonDetailData): void {
    this.notice.set('');
    this.dialog
      .open<PersonFormDialog, PersonFormDialogData, boolean>(PersonFormDialog, { ...FORM_DIALOG, data: { person } })
      .afterClosed()
      .subscribe((saved) => {
        if (!saved) return;
        this.notice.set('Дані оновлено');
        this.person.reload();
      });
  }

  protected delete(person: PersonDetailData): void {
    this.notice.set('');
    this.dialog
      .open<DeletePersonDialog, DeletePersonDialogData, boolean>(DeletePersonDialog, { ...FORM_DIALOG, data: { person } })
      .afterClosed()
      .subscribe((deleted) => {
        if (deleted) void this.router.navigate(['/people']);
      });
  }
}
