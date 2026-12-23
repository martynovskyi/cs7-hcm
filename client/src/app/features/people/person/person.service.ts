import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { type Observable, tap } from 'rxjs';
import type { PeoplePage, PersonDetailData, PersonSortField, SavePersonBody } from './person.types';

export type SortOrder = 'asc' | 'desc';

export interface PersonListQuery {
  page: number; // 1-based
  limit: number;
  search: string;
  sort: PersonSortField;
  order: SortOrder;
}

// HTTP access to /api/v1/people. `changed` ticks after any create/update/delete so lists can reload.
@Injectable({ providedIn: 'root' })
export class PersonService {
  private readonly http = inject(HttpClient);
  private readonly changedCounter = signal(0);
  readonly changed = this.changedCounter.asReadonly();

  list({ page, limit, search, sort, order }: PersonListQuery): Observable<PeoplePage> {
    let params = new HttpParams().set('page', page).set('limit', limit).set('sort', sort).set('order', order);
    if (search) params = params.set('search', search);
    return this.http.get<PeoplePage>('/api/v1/people', { params });
  }

  get(id: number): Observable<PersonDetailData> {
    return this.http.get<PersonDetailData>(`/api/v1/people/${id}`);
  }

  create(body: SavePersonBody): Observable<PersonDetailData> {
    return this.http.post<PersonDetailData>('/api/v1/people', body).pipe(tap(() => this.notifyChanged()));
  }

  update(id: number, body: SavePersonBody): Observable<PersonDetailData> {
    return this.http.patch<PersonDetailData>(`/api/v1/people/${id}`, body).pipe(tap(() => this.notifyChanged()));
  }

  delete(id: number): Observable<unknown> {
    return this.http.delete(`/api/v1/people/${id}`).pipe(tap(() => this.notifyChanged()));
  }

  private notifyChanged(): void {
    this.changedCounter.update((n) => n + 1);
  }
}
