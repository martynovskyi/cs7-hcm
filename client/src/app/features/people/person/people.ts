import { ChangeDetectionStrategy, Component, DestroyRef, computed, inject, signal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { Router, RouterLink } from '@angular/router';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatFormField, MatPrefix } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatPaginator, type PageEvent } from '@angular/material/paginator';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatSort, MatSortHeader, type Sort } from '@angular/material/sort';
import { MatTableModule } from '@angular/material/table';
import { Alert } from '@/shared/alert';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { formatDate } from '@/shared/format-date';
import { PersonFormDialog, type PersonFormDialogData } from './person-form-dialog';
import { PersonService, type SortOrder } from './person.service';
import { fullName, type Person, type PersonSortField } from './person.types';

const SEARCH_DEBOUNCE_MS = 300;

// Page with the list of people.
@Component({
  selector: 'app-people',
  imports: [
    RouterLink,
    MatTableModule,
    MatSort,
    MatSortHeader,
    MatPaginator,
    MatFormField,
    MatPrefix,
    MatInput,
    MatIcon,
    MatButton,
    MatIconButton,
    MatProgressSpinner,
    Alert,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './people.html',
  styleUrl: './people.scss',
})
export class People {
  private readonly people = inject(PersonService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);
  private readonly router = inject(Router);
  private searchTimer: ReturnType<typeof setTimeout> | undefined;

  protected readonly columns = ['full_name', 'birth_date', 'actions'];
  protected readonly canCreate = computed(() => this.auth.hasPermission('person:create'));
  protected readonly canUpdate = computed(() => this.auth.hasPermission('person:update'));
  // An import may both add and change people.
  protected readonly canImport = computed(() => this.canCreate() && this.canUpdate());
  protected readonly pageIndex = signal(0);
  protected readonly pageSize = signal(20);
  protected readonly searchInput = signal('');
  protected readonly search = signal('');
  protected readonly sort = signal<{ field: PersonSortField; order: SortOrder }>({ field: 'full_name', order: 'asc' });

  // Reloads whenever paging/search/sorting changes or any person is saved.
  protected readonly list = rxResource({
    params: () => ({
      page: this.pageIndex() + 1,
      limit: this.pageSize(),
      search: this.search(),
      sort: this.sort().field,
      order: this.sort().order,
      version: this.people.changed(),
    }),
    stream: ({ params }) => this.people.list(params),
  });
  protected readonly rows = computed<Person[]>(() => (this.list.hasValue() ? this.list.value().data : []));
  protected readonly total = computed(() => (this.list.hasValue() ? this.list.value().total : 0));

  protected readonly fullName = fullName;
  protected readonly formatDate = formatDate;

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.searchTimer));
  }

  protected onSearchInput(value: string): void {
    this.searchInput.set(value);
    clearTimeout(this.searchTimer);
    this.searchTimer = setTimeout(() => {
      this.search.set(value.trim());
      this.pageIndex.set(0);
    }, SEARCH_DEBOUNCE_MS);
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
    this.sort.set({ field: active as PersonSortField, order: direction || 'asc' });
    this.pageIndex.set(0);
  }

  protected open(person: Person): void {
    void this.router.navigate(['/people', person.id]);
  }

  protected create(): void {
    this.dialog.open<PersonFormDialog, PersonFormDialogData>(PersonFormDialog, { ...FORM_DIALOG, data: {} });
  }

  protected edit(person: Person, event: Event): void {
    event.stopPropagation();
    this.dialog.open<PersonFormDialog, PersonFormDialogData>(PersonFormDialog, { ...FORM_DIALOG, data: { person } });
  }
}
