import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { type Observable, tap } from 'rxjs';
import type { Department, DepartmentStatus, SaveDepartmentBody } from './department.types';

// HTTP access to /api/v1/departments. `changed` ticks after any create/update/delete so lists can reload.
@Injectable({ providedIn: 'root' })
export class DepartmentService {
  private readonly http = inject(HttpClient);
  private readonly changedCounter = signal(0);
  readonly changed = this.changedCounter.asReadonly();

  list(): Observable<Department[]> {
    return this.http.get<Department[]>('/api/v1/departments');
  }

  create(body: SaveDepartmentBody): Observable<Department> {
    return this.http.post<Department>('/api/v1/departments', body).pipe(tap(() => this.notifyChanged()));
  }

  update(id: number, body: SaveDepartmentBody): Observable<Department> {
    return this.http.patch<Department>(`/api/v1/departments/${id}`, body).pipe(tap(() => this.notifyChanged()));
  }

  setStatus(id: number, status: DepartmentStatus): Observable<Department> {
    return this.http
      .patch<Department>(`/api/v1/departments/${id}/status`, { status })
      .pipe(tap(() => this.notifyChanged()));
  }

  delete(id: number): Observable<unknown> {
    return this.http.delete(`/api/v1/departments/${id}`).pipe(tap(() => this.notifyChanged()));
  }

  private notifyChanged(): void {
    this.changedCounter.update((n) => n + 1);
  }
}
