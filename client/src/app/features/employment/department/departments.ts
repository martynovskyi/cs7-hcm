import { ChangeDetectionStrategy, Component, computed, inject, linkedSignal, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { RouterLink } from '@angular/router';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { RegisterList, type RegisterWords } from '../register/register-list';
import { DeleteDepartmentDialog, type DeleteDepartmentDialogData } from './delete-department-dialog';
import { DepartmentFormDialog, type DepartmentFormDialogData } from './department-form-dialog';
import { DepartmentService } from './department.service';
import type { Department } from './department.types';

// List of departments (/hr/departments).
@Component({
  selector: 'app-departments',
  imports: [RouterLink, MatIcon, MatButton, MatProgressSpinner, Alert, RegisterList],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './departments.html',
  styleUrl: './departments.scss',
})
export class Departments {
  private readonly departments = inject(DepartmentService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);

  protected readonly words: RegisterWords = {
    searchPlaceholder: 'Назва або скорочення',
    inactive: 'Неактивний',
    activate: 'Зробити активним',
    deactivate: 'Зробити неактивним',
    empty: 'Ще немає жодного підрозділу',
    noneWithStatus: 'Немає підрозділів з таким станом',
  };
  protected readonly statusLoading = signal(false);
  protected readonly statusError = signal('');
  protected readonly canCreate = computed(() => this.auth.hasPermission('department:create'));
  // An import shows existing departments next to the new ones.
  protected readonly canImport = computed(() => this.canCreate() && this.auth.hasPermission('department:read'));
  protected readonly canUpdate = computed(() => this.auth.hasPermission('department:update'));
  protected readonly canDelete = computed(() => this.auth.hasPermission('department:delete'));

  protected readonly list = rxResource({
    params: () => ({ version: this.departments.changed() }),
    stream: () => this.departments.list(),
  });
  // Keeps the loaded ones while they reload after a change, and with them the search and the filter.
  protected readonly rows = linkedSignal<Department[] | undefined, Department[] | undefined>({
    source: () => (this.list.hasValue() ? this.list.value() : undefined),
    computation: (loaded, previous) => loaded ?? previous?.value,
  });

  // Without a department, creates a new one.
  protected edit(department?: Department): void {
    this.dialog.open<DepartmentFormDialog, DepartmentFormDialogData>(DepartmentFormDialog, { ...FORM_DIALOG, data: { department } });
  }

  // Not confirmed, because it can be undone the same way.
  protected toggleStatus(department: Department): void {
    this.statusError.set('');
    this.statusLoading.set(true);
    this.departments.setStatus(department.id, department.status === 'active' ? 'inactive' : 'active').subscribe({
      next: () => this.statusLoading.set(false),
      error: (err: unknown) => {
        this.statusLoading.set(false);
        this.statusError.set(apiErrorMessage(err, 'Не вдалося змінити стан підрозділу'));
      },
    });
  }

  protected delete(department: Department): void {
    this.dialog.open<DeleteDepartmentDialog, DeleteDepartmentDialogData>(DeleteDepartmentDialog, { ...FORM_DIALOG, data: { department } });
  }
}
