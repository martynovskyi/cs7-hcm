import { ChangeDetectionStrategy, Component, DestroyRef, computed, effect, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormField, MatPrefix } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatMenu, MatMenuContent, MatMenuItem, MatMenuTrigger } from '@angular/material/menu';
import { MatPaginator, type PageEvent } from '@angular/material/paginator';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatOption, MatSelect } from '@angular/material/select';
import { MatSort, MatSortHeader, type Sort } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { fullName } from '@/features/people/person/person.types';
import { Alert } from '@/shared/alert';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { formatDate } from '@/shared/format-date';
import { DeleteEmploymentDialog, type DeleteEmploymentDialogData } from './delete-employment-dialog';
import { EMPLOYMENT_DIALOG, EmploymentFormDialog, type EmploymentFormDialogData } from './employment-form-dialog';
import { EmploymentService } from './employment.service';
import {
  employmentStatusLabel,
  mainPositions,
  type Employment,
  type EmploymentFilter,
  type EmploymentSortField,
} from './employment.types';

const SEARCH_DEBOUNCE_MS = 300;

// Page with the list of employments. Starts with the current ones.
@Component({
  selector: 'app-employees',
  imports: [
    RouterLink,
    MatTableModule,
    MatSort,
    MatSortHeader,
    MatPaginator,
    MatFormField,
    MatPrefix,
    MatInput,
    MatSelect,
    MatOption,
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
  templateUrl: './employees.html',
  styleUrl: './employments.scss',
})
export class Employees {
  private readonly employments = inject(EmploymentService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private searchTimer: ReturnType<typeof setTimeout> | undefined;

  protected readonly columns = ['full_name', 'position', 'start_date', 'end_date', 'status', 'actions'];
  protected readonly filters: { value: EmploymentFilter; label: string }[] = [
    { value: 'current', label: 'Працюють зараз' },
    { value: 'upcoming', label: 'Ще не розпочали' },
    { value: 'ended', label: 'Завершені' },
    { value: 'all', label: 'Усі' },
  ];
  // The person to hire is chosen from the list of people.
  protected readonly canCreate = computed(
    () => this.auth.hasPermission('employment:create') && this.auth.hasPermission('person:read'),
  );
  protected readonly canUpdate = computed(() => this.auth.hasPermission('employment:update'));
  protected readonly canDelete = computed(() => this.auth.hasPermission('employment:delete'));
  protected readonly pageIndex = signal(0);
  protected readonly pageSize = signal(20);
  protected readonly searchInput = signal('');
  protected readonly search = signal('');
  protected readonly status = signal<EmploymentFilter>('current');
  protected readonly sort = signal<{ field: EmploymentSortField; order: 'asc' | 'desc' }>({
    field: 'full_name',
    order: 'asc',
  });

  // Reloads whenever paging/filters/sorting change or any employment is saved.
  protected readonly list = rxResource({
    params: () => ({
      page: this.pageIndex() + 1,
      limit: this.pageSize(),
      search: this.search(),
      status: this.status(),
      sort: this.sort().field,
      order: this.sort().order,
      version: this.employments.changed(),
    }),
    stream: ({ params }) => this.employments.list(params),
  });
  protected readonly rows = computed<Employment[]>(() => (this.list.hasValue() ? this.list.value().data : []));
  protected readonly total = computed(() => (this.list.hasValue() ? this.list.value().total : 0));

  protected readonly mainPositions = mainPositions;
  protected readonly statusLabel = employmentStatusLabel;
  protected readonly fullName = fullName;
  protected readonly formatDate = formatDate;

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.searchTimer));
    // Deleting or dismissing the last one on a page leaves it empty: go to the new last page.
    effect(() => {
      if (this.list.hasValue() && this.rows().length === 0 && this.total() > 0) {
        this.pageIndex.set(Math.ceil(this.total() / this.pageSize()) - 1);
      }
    });
  }

  protected onSearchInput(value: string): void {
    this.searchInput.set(value);
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.search.set(value.trim());
      this.pageIndex.set(0);
    }, SEARCH_DEBOUNCE_MS);
  }

  protected onStatus(value: EmploymentFilter): void {
    this.status.set(value);
    this.pageIndex.set(0);
  }

  protected onPage(event: PageEvent): void {
    if (event.pageSize !== this.pageSize()) {
      this.pageSize.set(event.pageSize);
      this.pageIndex.set(0);
    } else {
      this.pageIndex.set(event.pageIndex);
    }
  }

  // The sortable columns are named after the API's sort fields.
  protected onSort({ active, direction }: Sort): void {
    this.sort.set({ field: active as EmploymentSortField, order: direction || 'asc' });
    this.pageIndex.set(0);
  }

  // Without an employment, hires someone.
  protected edit(employment?: Employment): void {
    this.dialog.open<EmploymentFormDialog, EmploymentFormDialogData>(EmploymentFormDialog, {
      ...EMPLOYMENT_DIALOG,
      data: { employment },
    });
  }

  protected delete(employment: Employment): void {
    this.dialog.open<DeleteEmploymentDialog, DeleteEmploymentDialogData>(DeleteEmploymentDialog, {
      ...FORM_DIALOG,
      data: { employment },
    });
  }
}
