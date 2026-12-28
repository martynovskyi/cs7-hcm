import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { RouterLink } from '@angular/router';
import { Alert } from '@/shared/alert';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { DeletePositionDialog, type DeletePositionDialogData } from './delete-position-dialog';
import { PositionFormDialog, type PositionFormDialogData } from './position-form-dialog';
import { PositionService } from './position.service';
import type { Position } from './position.types';

// List of positions (/hr/positions).
@Component({
  selector: 'app-positions',
  imports: [RouterLink, MatTableModule, MatIcon, MatButton, MatIconButton, MatProgressSpinner, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './positions.html',
  styleUrl: './positions.scss',
})
export class Positions {
  private readonly positions = inject(PositionService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);

  protected readonly columns = ['name', 'actions'];
  protected readonly canCreate = computed(() => this.auth.hasPermission('position:create'));
  // An import shows existing positions next to the new ones.
  protected readonly canImport = computed(() => this.canCreate() && this.auth.hasPermission('position:read'));
  protected readonly canUpdate = computed(() => this.auth.hasPermission('position:update'));
  protected readonly canDelete = computed(() => this.auth.hasPermission('position:delete'));

  protected readonly list = rxResource({
    params: () => ({ version: this.positions.changed() }),
    stream: () => this.positions.list(),
  });
  protected readonly rows = computed<Position[]>(() => (this.list.hasValue() ? this.list.value() : []));

  // Without a position, creates a new one.
  protected edit(position?: Position): void {
    this.dialog.open<PositionFormDialog, PositionFormDialogData>(PositionFormDialog, { ...FORM_DIALOG, data: { position } });
  }

  protected delete(position: Position): void {
    this.dialog.open<DeletePositionDialog, DeletePositionDialogData>(DeletePositionDialog, { ...FORM_DIALOG, data: { position } });
  }
}
