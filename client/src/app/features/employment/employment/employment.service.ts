import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { type Observable, tap } from 'rxjs';
import type {
  Employment,
  EmploymentFilter,
  EmploymentSortField,
  EmploymentsPage,
  SaveEmploymentBody,
} from './employment.types';

export interface EmploymentListQuery {
  page: number; // 1-based
  limit: number;
  search: string;
  status: EmploymentFilter;
  sort: EmploymentSortField;
  order: 'asc' | 'desc';
}

// HTTP access to employments. `changed` ticks after any create/update/delete so lists can reload.
@Injectable({ providedIn: 'root' })
export class EmploymentService {
  private readonly http = inject(HttpClient);
  private readonly changedCounter = signal(0);
  readonly changed = this.changedCounter.asReadonly();

  list({ page, limit, search, status, sort, order }: EmploymentListQuery): Observable<EmploymentsPage> {
    let params = new HttpParams()
      .set('page', page)
      .set('limit', limit)
      .set('status', status)
      .set('sort', sort)
      .set('order', order);
    if (search) params = params.set('search', search);
    return this.http.get<EmploymentsPage>('/api/v1/employments', { params });
  }

  get(id: number): Observable<Employment> {
    return this.http.get<Employment>(`/api/v1/employments/${id}`);
  }

  listByPerson(personId: number): Observable<Employment[]> {
    return this.http.get<Employment[]>(`/api/v1/people/${personId}/employments`);
  }

  create(personId: number, body: SaveEmploymentBody): Observable<Employment> {
    return this.http
      .post<Employment>(`/api/v1/people/${personId}/employments`, body)
      .pipe(tap(() => this.notifyChanged()));
  }

  update(id: number, body: SaveEmploymentBody): Observable<Employment> {
    return this.http.patch<Employment>(`/api/v1/employments/${id}`, body).pipe(tap(() => this.notifyChanged()));
  }

  delete(id: number): Observable<unknown> {
    return this.http.delete(`/api/v1/employments/${id}`).pipe(tap(() => this.notifyChanged()));
  }

  private notifyChanged(): void {
    this.changedCounter.update((n) => n + 1);
  }
}
