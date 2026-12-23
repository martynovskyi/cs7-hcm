import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatButtonToggle, MatButtonToggleGroup } from '@angular/material/button-toggle';
import { MatFormField } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatPaginator, type PageEvent } from '@angular/material/paginator';
import { MatOption, MatSelect } from '@angular/material/select';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { AuthService } from '@/shared/auth.service';
import { formatDate } from '@/shared/format-date';
import { fullName, type Person } from '../person/person.types';
import { PersonImportService } from './person-import.service';
import {
  decideRest,
  initialDecisions,
  toConfirmRows,
  type Decision,
  type Decisions,
  type ImportPreview,
  type ImportResult,
  type ImportRow,
  type ImportStatus,
} from './person-import.types';

const MAX_FILE_SIZE = 2 * 1024 * 1024; // the server's limit

const STATUSES: { status: ImportStatus; label: string; filterLabel: string }[] = [
  { status: 'new', label: 'Новий', filterLabel: 'Нові' },
  { status: 'conflict', label: 'Конфлікт', filterLabel: 'Конфлікти' },
  { status: 'duplicate', label: 'Повтор', filterLabel: 'Повтори у файлі' },
  { status: 'unchanged', label: 'Без змін', filterLabel: 'Без змін' },
  { status: 'invalid', label: 'Помилка', filterLabel: 'Помилки' },
];

// Imports people from a CSV file: choose the file, decide about similar people, confirm.
@Component({
  selector: 'app-person-import',
  imports: [
    RouterLink,
    MatButton,
    MatButtonToggle,
    MatButtonToggleGroup,
    MatFormField,
    MatIcon,
    MatPaginator,
    MatSelect,
    MatOption,
    MatTableModule,
    Alert,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './person-import.html',
  styleUrl: './person-import.scss',
})
export class PersonImport {
  private readonly imports = inject(PersonImportService);
  private readonly auth = inject(AuthService);

  protected readonly canImport = computed(() =>
    ['person:read', 'person:create', 'person:update'].every((p) => this.auth.hasPermission(p)),
  );
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly result = signal<ImportResult | null>(null);
  protected readonly fileName = signal('');
  protected readonly preview = signal<ImportPreview | null>(null);
  protected readonly decisions = signal<Decisions>(new Map());

  protected readonly rows = computed(() => this.preview()?.rows ?? []);
  // Statuses found in the file, with the number of rows.
  protected readonly counts = computed(() =>
    STATUSES.map((s) => ({ ...s, count: this.rows().filter((r) => r.status === s.status).length })).filter(
      (s) => s.count > 0,
    ),
  );
  protected readonly undecided = computed(() => [...this.decisions().values()].filter((d) => d === null).length);
  private readonly confirmRows = computed(() => toConfirmRows(this.rows(), this.decisions()));
  protected readonly toUpdate = computed(() => this.confirmRows().filter((r) => r.person_id !== null).length);
  protected readonly toCreate = computed(() => this.confirmRows().length - this.toUpdate());
  protected readonly toSkip = computed(() => this.rows().length - this.confirmRows().length - this.undecided());

  protected readonly filter = signal<ImportStatus | 'all'>('all');
  protected readonly pageIndex = signal(0);
  protected readonly pageSize = signal(20);
  protected readonly filtered = computed(() =>
    this.filter() === 'all' ? this.rows() : this.rows().filter((r) => r.status === this.filter()),
  );
  protected readonly visible = computed(() => {
    const start = this.pageIndex() * this.pageSize();
    return this.filtered().slice(start, start + this.pageSize());
  });

  protected readonly columns = ['line', 'person', 'birth_date', 'status', 'decision'];

  protected choose(input: HTMLInputElement): void {
    const file = input.files?.[0];
    input.value = ''; // so that the same file can be chosen again after a correction
    if (!file) return;
    this.reset();
    if (file.size > MAX_FILE_SIZE) {
      this.error.set('Файл завеликий: не більше 2 МБ');
      return;
    }
    this.loading.set(true);
    this.imports.preview(file).subscribe({
      next: (preview) => {
        this.loading.set(false);
        this.fileName.set(file.name);
        this.preview.set(preview);
        this.decisions.set(initialDecisions(preview.rows));
      },
      error: (err: unknown) => {
        this.loading.set(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося прочитати файл'));
      },
    });
  }

  protected reset(): void {
    this.preview.set(null);
    this.decisions.set(new Map());
    this.error.set('');
    this.result.set(null);
    this.setFilter('all');
  }

  protected setFilter(filter: ImportStatus | 'all'): void {
    this.filter.set(filter);
    this.pageIndex.set(0);
  }

  protected onPage(event: PageEvent): void {
    this.pageIndex.set(event.pageSize === this.pageSize() ? event.pageIndex : 0);
    this.pageSize.set(event.pageSize);
  }

  protected decide(row: ImportRow, decision: Decision): void {
    this.decisions.update((prev) => new Map(prev).set(row.line, decision));
  }

  protected decideRest(action: 'create' | 'skip' | 'update'): void {
    this.decisions.update((prev) => decideRest(this.rows(), prev, action));
  }

  protected confirm(): void {
    this.error.set('');
    this.loading.set(true);
    this.imports.confirm(this.confirmRows()).subscribe({
      next: (result) => {
        this.loading.set(false);
        this.reset();
        this.result.set(result);
      },
      error: (err: unknown) => {
        this.loading.set(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося імпортувати дані'));
      },
    });
  }

  protected statusLabel(row: ImportRow): string {
    return STATUSES.find((s) => s.status === row.status)?.label ?? row.status;
  }

  protected rowName(row: ImportRow): string {
    return fullName({ surname: row.surname ?? '', name: row.name ?? '', patronymic: row.patronymic }) || '—';
  }

  protected rowDate(row: ImportRow): string {
    if (!row.birth_date) return '—';
    return /^\d{4}-\d{2}-\d{2}$/.test(row.birth_date) ? formatDate(row.birth_date) : row.birth_date;
  }

  protected describe(person: Person): string {
    const born = person.birth_date ? `, ${formatDate(person.birth_date)}` : '';
    return `${fullName(person)}${born} (ID ${person.id})`;
  }
}
