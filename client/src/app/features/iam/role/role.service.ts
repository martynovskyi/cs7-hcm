import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { type Observable, tap } from 'rxjs';
import type { PermissionInfo, Role, RoleDetail, RolePermission } from './role.types';

export interface SaveRoleBody {
  name: string;
  // The full wanted set; it replaces the current one.
  permissions: RolePermission[];
}

// HTTP access to /api/v1/roles and /api/v1/permissions. `changed` ticks after any change so lists can reload.
@Injectable({ providedIn: 'root' })
export class RoleService {
  private readonly http = inject(HttpClient);
  private readonly changedCounter = signal(0);
  readonly changed = this.changedCounter.asReadonly();

  list(): Observable<Role[]> {
    return this.http.get<Role[]>('/api/v1/roles');
  }

  get(id: number): Observable<RoleDetail> {
    return this.http.get<RoleDetail>(`/api/v1/roles/${id}`);
  }

  create(body: SaveRoleBody): Observable<unknown> {
    return this.http.post('/api/v1/roles', body).pipe(tap(() => this.notifyChanged()));
  }

  update(id: number, body: SaveRoleBody): Observable<unknown> {
    return this.http.patch(`/api/v1/roles/${id}`, body).pipe(tap(() => this.notifyChanged()));
  }

  delete(id: number): Observable<unknown> {
    return this.http.delete(`/api/v1/roles/${id}`).pipe(tap(() => this.notifyChanged()));
  }

  listPermissions(): Observable<PermissionInfo[]> {
    return this.http.get<PermissionInfo[]>('/api/v1/permissions');
  }

  private notifyChanged(): void {
    this.changedCounter.update((n) => n + 1);
  }
}
