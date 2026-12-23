import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { Alert } from '@/shared/alert';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { DeleteRoleDialog, type DeleteRoleDialogData } from './delete-role-dialog';
import { RoleFormDialog, type RoleFormDialogData } from './role-form-dialog';
import { RoleService } from './role.service';
import type { Role } from './role.types';

// Wide enough for the permission grid.
const ROLE_DIALOG = { ...FORM_DIALOG, width: '720px' };

// Settings section with the list of roles.
@Component({
  selector: 'app-roles',
  imports: [MatTableModule, MatIcon, MatButton, MatIconButton, MatProgressSpinner, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './roles.html',
  styleUrl: './roles.scss',
})
export class Roles {
  private readonly roles = inject(RoleService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);

  protected readonly columns = ['id', 'name', 'actions'];
  protected readonly canCreate = computed(() => this.auth.hasPermission('role:create'));
  protected readonly canUpdate = computed(() => this.auth.hasPermission('role:update'));
  protected readonly canDelete = computed(() => this.auth.hasPermission('role:delete'));

  protected readonly list = rxResource({
    params: () => ({ version: this.roles.changed() }),
    stream: () => this.roles.list(),
  });
  protected readonly rows = computed<Role[]>(() => (this.list.hasValue() ? this.list.value() : []));

  protected create(): void {
    this.dialog.open<RoleFormDialog, RoleFormDialogData>(RoleFormDialog, { ...ROLE_DIALOG, data: {} });
  }

  protected edit(role: Role): void {
    this.dialog.open<RoleFormDialog, RoleFormDialogData>(RoleFormDialog, { ...ROLE_DIALOG, data: { roleId: role.id } });
  }

  protected delete(role: Role): void {
    this.dialog.open<DeleteRoleDialog, DeleteRoleDialogData>(DeleteRoleDialog, { ...FORM_DIALOG, data: { role } });
  }
}
