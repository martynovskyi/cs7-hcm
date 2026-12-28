import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { MatButton } from '@angular/material/button';
import { MatButtonToggle, MatButtonToggleGroup } from '@angular/material/button-toggle';
import { MatCheckbox } from '@angular/material/checkbox';
import { MatIcon } from '@angular/material/icon';
import { MatPaginator, type PageEvent } from '@angular/material/paginator';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { AuthService } from '@/shared/auth.service';
import { DepartmentImportService } from './department-import.service';
import type { ImportPreview, ImportResult, ImportRow, ImportStatus } from './department-import.types';

const MAX_FILE_SIZE = 2 * 1024 * 1024; // the server's limit

const STATUSES: { status: ImportStatus; label: string; filterLabel: string }[] = [
  { status: 'new', label: 'Новий', filterLabel: 'Нові' },
  { status: 'existing', label: 'Вже існує', filterLabel: 'Вже існують' },
  { status: 'duplicate', label: 'Повтор', filterLabel: 'Повтори у файлі' },
  { status: 'invalid', label: 'Помилка', filterLabel: 'Помилки' },
];

// Imports departments from a CSV file (/hr/departments/import): choose the file, check the new ones, confirm.
@Component({
  selector: 'app-department-import',
  imports: [
    RouterLink,
    MatButton,
    MatButtonToggle,
    MatButtonToggleGroup,
    MatCheckbox,
    MatIcon,
    MatPaginator,
    MatTableModule,
    Alert,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './department-import.html',
  styleUrl: './department-import.scss',
})
export class DepartmentImport {
  private readonly imports = inject(DepartmentImportService);
  private readonly auth = inject(AuthService);

  protected readonly canImport = computed(() =>
    ['department:read', 'department:create'].every((p) => this.auth.hasPermission(p)),
  );
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly result = signal<ImportResult | null>(null);
  protected readonly fileName = signal('');
  protected readonly preview = signal<ImportPreview | null>(null);
  // Lines of the new departments the user does not want.
  protected readonly excluded = signal<ReadonlySet<number>>(new Set());

  protected readonly rows = computed(() => this.preview()?.rows ?? []);
  // Statuses found in the file, with the number of rows.
  protected readonly counts = computed(() =>
    STATUSES.map((s) => ({ ...s, count: this.rows().filter((r) => r.status === s.status).length })).filter(
      (s) => s.count > 0,
    ),
  );
  protected readonly toCreate = computed(() =>
    this.rows().filter((r) => r.status === 'new' && !this.excluded().has(r.line)),
  );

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

  protected readonly columns = ['line', 'name', 'short_name', 'status', 'decision'];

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
      },
      error: (err: unknown) => {
        this.loading.set(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося прочитати файл'));
      },
    });
  }

  protected reset(): void {
    this.preview.set(null);
    this.excluded.set(new Set());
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

  protected include(row: ImportRow, wanted: boolean): void {
    this.excluded.update((prev) => {
      const next = new Set(prev);
      if (wanted) next.delete(row.line);
      else next.add(row.line);
      return next;
    });
  }

  protected confirm(): void {
    this.error.set('');
    this.loading.set(true);
    this.imports.confirm(this.toCreate().map(({ name, short_name }) => ({ name, short_name }))).subscribe({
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
}
