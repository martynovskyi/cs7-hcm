import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { type Observable, tap } from 'rxjs';
import type { Position, PositionStatus, SavePositionBody } from './position.types';

// HTTP access to /api/v1/positions. `changed` ticks after any create/update/delete so lists can reload.
@Injectable({ providedIn: 'root' })
export class PositionService {
  private readonly http = inject(HttpClient);
  private readonly changedCounter = signal(0);
  readonly changed = this.changedCounter.asReadonly();

  list(): Observable<Position[]> {
    return this.http.get<Position[]>('/api/v1/positions');
  }

  create(body: SavePositionBody): Observable<Position> {
    return this.http.post<Position>('/api/v1/positions', body).pipe(tap(() => this.notifyChanged()));
  }

  update(id: number, body: SavePositionBody): Observable<Position> {
    return this.http.patch<Position>(`/api/v1/positions/${id}`, body).pipe(tap(() => this.notifyChanged()));
  }

  setStatus(id: number, status: PositionStatus): Observable<Position> {
    return this.http
      .patch<Position>(`/api/v1/positions/${id}/status`, { status })
      .pipe(tap(() => this.notifyChanged()));
  }

  delete(id: number): Observable<unknown> {
    return this.http.delete(`/api/v1/positions/${id}`).pipe(tap(() => this.notifyChanged()));
  }

  private notifyChanged(): void {
    this.changedCounter.update((n) => n + 1);
  }
}
