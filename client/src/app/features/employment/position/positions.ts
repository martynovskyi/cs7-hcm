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
import { DeletePositionDialog, type DeletePositionDialogData } from './delete-position-dialog';
import { PositionFormDialog, type PositionFormDialogData } from './position-form-dialog';
import { PositionService } from './position.service';
import type { Position } from './position.types';

// List of positions (/hr/positions).
@Component({
  selector: 'app-positions',
  imports: [RouterLink, MatIcon, MatButton, MatProgressSpinner, Alert, RegisterList],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './positions.html',
  styleUrl: './positions.scss',
})
export class Positions {
  private readonly positions = inject(PositionService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);

  protected readonly words: RegisterWords = {
    searchPlaceholder: 'Назва посади',
    inactive: 'Неактивна',
    activate: 'Зробити активною',
    deactivate: 'Зробити неактивною',
    empty: 'Ще немає жодної посади',
    noneWithStatus: 'Немає посад з таким станом',
  };
  protected readonly statusLoading = signal(false);
  protected readonly statusError = signal('');
  protected readonly canCreate = computed(() => this.auth.hasPermission('position:create'));
  // An import shows existing positions next to the new ones.
  protected readonly canImport = computed(() => this.canCreate() && this.auth.hasPermission('position:read'));
  protected readonly canUpdate = computed(() => this.auth.hasPermission('position:update'));
  protected readonly canDelete = computed(() => this.auth.hasPermission('position:delete'));

  protected readonly list = rxResource({
    params: () => ({ version: this.positions.changed() }),
    stream: () => this.positions.list(),
  });
  // Keeps the loaded ones while they reload after a change, and with them the search and the filter.
  protected readonly rows = linkedSignal<Position[] | undefined, Position[] | undefined>({
    source: () => (this.list.hasValue() ? this.list.value() : undefined),
    computation: (loaded, previous) => loaded ?? previous?.value,
  });

  // Without a position, creates a new one.
  protected edit(position?: Position): void {
    this.dialog.open<PositionFormDialog, PositionFormDialogData>(PositionFormDialog, { ...FORM_DIALOG, data: { position } });
  }

  // Not confirmed, because it can be undone the same way.
  protected toggleStatus(position: Position): void {
    this.statusError.set('');
    this.statusLoading.set(true);
    this.positions.setStatus(position.id, position.status === 'active' ? 'inactive' : 'active').subscribe({
      next: () => this.statusLoading.set(false),
      error: (err: unknown) => {
        this.statusLoading.set(false);
        this.statusError.set(apiErrorMessage(err, 'Не вдалося змінити стан посади'));
      },
    });
  }

  protected delete(position: Position): void {
    this.dialog.open<DeletePositionDialog, DeletePositionDialogData>(DeletePositionDialog, { ...FORM_DIALOG, data: { position } });
  }
}
