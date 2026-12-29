import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { rxResource, toSignal } from '@angular/core/rxjs-interop';
import { FormControl, NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatAutocomplete, MatAutocompleteTrigger } from '@angular/material/autocomplete';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatOption, MatSelect } from '@angular/material/select';
import { catchError, debounceTime, filter, map, of, startWith, switchMap } from 'rxjs';
import { PersonService } from '@/features/people/person/person.service';
import { fullName, type Person } from '@/features/people/person/person.types';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { DateField } from '@/shared/date-field';
import { FORM_DIALOG } from '@/shared/dialog';
import { formatDate, toIsoDate } from '@/shared/format-date';
import { DepartmentService } from '../department/department.service';
import { PositionService } from '../position/position.service';
import { EmploymentService } from './employment.service';
import { MAX_POSITIONS, type Employment, type EmploymentPerson, type EmploymentPosition } from './employment.types';

const SEARCH_DEBOUNCE_MS = 300;
const MAX_SUGGESTIONS = 10;

// Wide enough for a position next to its FTE.
export const EMPLOYMENT_DIALOG = { ...FORM_DIALOG, width: '720px' };

export interface EmploymentFormDialogData {
  // Edit this employment; omit to hire someone.
  employment?: Employment;
  // Who to hire; omit to let the user choose.
  person?: EmploymentPerson;
}

// Hires a person or edits an employment. Closes with `true` once saved.
@Component({
  selector: 'app-employment-form-dialog',
  imports: [
    ReactiveFormsModule,
    MatDialogTitle,
    MatDialogContent,
    MatDialogActions,
    MatButton,
    MatIconButton,
    MatIcon,
    MatFormField,
    MatInput,
    MatSelect,
    MatOption,
    MatAutocomplete,
    MatAutocompleteTrigger,
    Alert,
    DateField,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './employment-form-dialog.html',
  styles: `
    .position { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; margin-bottom: 24px; }
    /* Long names are shortened instead of widening the table. */
    .attr-table { table-layout: fixed; }
    .position-select { flex: 1 1 160px; min-width: 0; }
    .department-select { flex: 1 0 100%; min-width: 0; }
    .fte { flex: 0 0 88px; }
    .date { flex: 1 1 160px; min-width: 0; }
    @media (max-width: 599.98px) {
      .attr-table th, .attr-table td { display: block; width: auto; }
      .attr-table th { padding-bottom: 0; border-bottom: 0; }
      .position-select { flex-basis: 100%; }
    }
  `,
})
export class EmploymentFormDialog {
  private readonly data = inject<EmploymentFormDialogData>(MAT_DIALOG_DATA);
  protected readonly dialogRef = inject<MatDialogRef<EmploymentFormDialog, boolean>>(MatDialogRef);
  private readonly employments = inject(EmploymentService);
  private readonly positionService = inject(PositionService);
  private readonly departmentService = inject(DepartmentService);
  private readonly people = inject(PersonService);

  private readonly employment = this.data.employment;
  protected readonly person = this.employment?.person ?? this.data.person;
  protected readonly isEdit = this.employment !== undefined;
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  private readonly fb = inject(NonNullableFormBuilder);
  protected readonly form = this.fb.group({
    positions: this.fb.array(
      this.employment?.positions.map((p) => this.positionGroup(p.fte, p)) ?? [this.positionGroup(100)],
    ),
  });

  protected readonly positionOptions = rxResource({ stream: () => this.positionService.list() });
  protected readonly departmentOptions = rxResource({ stream: () => this.departmentService.list() });
  // Inactive ones cannot be chosen, except those the employment has already.
  protected readonly availablePositions = computed(() => {
    const current = this.employment?.positions.map((p) => p.position.id);
    const all = this.positionOptions.hasValue() ? this.positionOptions.value() : [];
    return all.filter((t) => t.status === 'active' || current?.includes(t.id));
  });
  protected readonly availableDepartments = computed(() => {
    const current = this.employment?.positions.map((p) => p.department?.id);
    const all = this.departmentOptions.hasValue() ? this.departmentOptions.value() : [];
    return all.filter((d) => d.status === 'active' || current?.includes(d.id));
  });

  // Holds the typed text until a suggestion is chosen.
  protected readonly personControl = new FormControl<Person | string>('', { nonNullable: true });
  protected readonly suggestions = toSignal(
    this.personControl.valueChanges.pipe(
      filter((value) => typeof value === 'string'),
      startWith(''),
      debounceTime(SEARCH_DEBOUNCE_MS),
      filter(() => !this.person),
      switchMap((value) =>
        this.people
          .list({ page: 1, limit: MAX_SUGGESTIONS, search: value.trim(), sort: 'full_name', order: 'asc' })
          .pipe(
            map((page) => page.data),
            catchError((err: unknown) => {
              this.error.set(apiErrorMessage(err, 'Не вдалося завантажити список людей'));
              return of([]);
            }),
          ),
      ),
    ),
    { initialValue: [] },
  );

  protected readonly fullName = fullName;
  protected readonly formatDate = formatDate;
  protected readonly displayPerson = (value: Person | string): string =>
    typeof value === 'string' ? value : fullName(value);

  protected readonly maxPositions = MAX_POSITIONS;

  protected get positions() {
    return this.form.controls.positions;
  }

  // Positions that have ended take no time any more.
  protected totalFte(): number {
    const today = toIsoDate(new Date());
    return this.positions
      .getRawValue()
      .filter((p) => !p.endDate || p.endDate >= today)
      .reduce((sum, p) => sum + (p.fte ?? 0), 0);
  }

  // Suggests what is left of a full-time job.
  protected addPosition(): void {
    const left = 100 - this.totalFte();
    this.positions.push(this.positionGroup(left > 0 ? left : null));
  }

  private positionGroup(fte: number | null, current?: EmploymentPosition) {
    return this.fb.group({
      positionId: [current?.position.id ?? null],
      departmentId: [current?.department?.id ?? null],
      fte: [fte],
      startDate: [current?.start_date ?? ''],
      endDate: [current?.end_date ?? ''],
    });
  }

  protected submit(): void {
    if (this.loading()) return;
    const chosen = this.personControl.value;
    const person = this.person ?? (typeof chosen === 'string' ? undefined : chosen);
    if (!person) {
      this.error.set('Оберіть людину зі списку');
      return;
    }
    if (this.positions.controls.some(({ controls: c }) => c.startDate.hasError('date') || c.endDate.hasError('date'))) {
      this.error.set('Некоректна дата');
      return;
    }
    const { positions } = this.form.getRawValue();
    // The server cannot read a fraction and would only answer that the request is invalid.
    if (positions.some(({ fte }) => fte !== null && !Number.isInteger(fte))) {
      this.error.set('Ставка має бути цілим числом від 1 до 200 %');
      return;
    }
    const body = {
      positions: positions.map(({ positionId, departmentId, fte, startDate, endDate }) => ({
        position_id: positionId,
        department_id: departmentId,
        fte,
        start_date: startDate || null,
        end_date: endDate || null,
      })),
    };

    this.error.set('');
    this.setLoading(true);
    (this.employment
      ? this.employments.update(this.employment.id, body)
      : this.employments.create(person.id, body)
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
