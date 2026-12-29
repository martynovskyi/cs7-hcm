import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatCheckbox } from '@angular/material/checkbox';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField, MatLabel } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatOption, MatSelect } from '@angular/material/select';
import { forkJoin, of } from 'rxjs';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { RoleService } from './role.service';
import { SCOPE_LABELS, permissionGrid, type PermissionGroup, type PermissionInfo, type Scope } from './role.types';

export interface RoleFormDialogData {
  // Edit this role; omit to create a new one.
  roleId?: number;
}

// Create-or-edit role dialog: name and permissions. Closes with `true` once saved.
@Component({
  selector: 'app-role-form-dialog',
  imports: [
    FormsModule,
    MatDialogTitle,
    MatDialogContent,
    MatDialogActions,
    MatButton,
    MatCheckbox,
    MatFormField,
    MatLabel,
    MatInput,
    MatProgressSpinner,
    MatSelect,
    MatOption,
    Alert,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './role-form-dialog.html',
  styles: `
    .grid { overflow-x: auto; }
    table { width: 100%; border-collapse: collapse; }
    caption { text-align: left; color: var(--mat-sys-on-surface-variant); }
    th { font-weight: 400; }
    th, td { padding: 4px 8px; text-align: center; border-bottom: 1px solid var(--mat-sys-outline-variant); }
    tr > :first-child { padding-left: 0; text-align: left; }
    tbody > tr:first-child > th { font-weight: 600; color: var(--mat-sys-on-surface); }
    .group th { padding-top: 16px; }
    .group mat-checkbox { margin-left: -11px; --mat-checkbox-label-text-weight: 600; }
    .group + tr > th, .group ~ tr > th { padding-left: 32px; }
    .spinner { display: flex; justify-content: center; padding: 16px 0; }
  `,
})
export class RoleFormDialog {
  private readonly roleId = inject<RoleFormDialogData>(MAT_DIALOG_DATA).roleId;
  protected readonly dialogRef = inject<MatDialogRef<RoleFormDialog, boolean>>(MatDialogRef);
  private readonly roles = inject(RoleService);

  protected readonly isEdit = this.roleId !== undefined;
  protected readonly name = signal('');
  private readonly permissions = signal<PermissionInfo[]>([]);
  protected readonly grid = computed(() => permissionGrid(this.permissions()));
  // Chosen permissions with their scope.
  protected readonly selected = signal<ReadonlyMap<string, Scope>>(new Map());
  protected readonly loaded = signal(false);
  protected readonly saving = signal(false);
  protected readonly error = signal('');

  protected readonly scopeLabels = SCOPE_LABELS;

  constructor() {
    forkJoin({
      permissions: this.roles.listPermissions(),
      role: this.roleId === undefined ? of(null) : this.roles.get(this.roleId),
    }).subscribe({
      next: ({ permissions, role }) => {
        this.permissions.set(permissions);
        this.name.set(role?.name ?? '');
        this.selected.set(new Map(role?.permissions.map((p) => [p.name, p.scope])));
        this.loaded.set(true);
      },
      error: (err: unknown) => this.error.set(apiErrorMessage(err, 'Не вдалося завантажити дані')),
    });
  }

  // Starts with the narrowest scope, so that wider access is always a deliberate choice. Other
  // operations are of no use without seeing the records, so they bring `read` along.
  protected toggle(permission: PermissionInfo, checked: boolean): void {
    this.selected.update((prev) => {
      const next = new Map(prev);
      if (!checked) {
        next.delete(permission.name);
        return next;
      }
      const read = this.permissions().find((p) => p.name === `${permission.name.split(':')[0]}:read`);
      for (const p of [permission, read]) {
        if (p && !next.has(p.name)) next.set(p.name, p.scopes[0] ?? 'all');
      }
      return next;
    });
  }

  protected chosenIn(group: PermissionGroup): 'all' | 'some' | 'none' {
    const chosen = group.permissions.filter((p) => this.selected().has(p.name)).length;
    if (chosen === 0) return 'none';
    return chosen === group.permissions.length ? 'all' : 'some';
  }

  // Permissions that were already chosen keep their scope.
  protected toggleGroup(group: PermissionGroup, checked: boolean): void {
    for (const permission of group.permissions) this.toggle(permission, checked);
  }

  protected setScope(name: string, scope: Scope): void {
    this.selected.update((prev) => new Map(prev).set(name, scope));
  }

  protected submit(): void {
    if (this.saving() || !this.loaded()) return;
    const body = {
      name: this.name(),
      permissions: [...this.selected()].map(([name, scope]) => ({ name, scope })),
    };
    this.error.set('');
    this.setSaving(true);
    (this.roleId === undefined ? this.roles.create(body) : this.roles.update(this.roleId, body)).subscribe({
      next: () => {
        this.setSaving(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setSaving(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося зберегти роль'));
      },
    });
  }

  private setSaving(saving: boolean): void {
    this.saving.set(saving);
    this.dialogRef.disableClose = saving;
  }
}
