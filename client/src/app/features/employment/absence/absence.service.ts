import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { type Observable, tap } from 'rxjs';
import type { AbsenceOverview, SaveAbsenceBody, SaveVacationBalanceBody } from './absence.types';

// HTTP access to days off and vacation balances. `changed` ticks after any change so the page can reload.
@Injectable({ providedIn: 'root' })
export class AbsenceService {
  private readonly http = inject(HttpClient);
  private readonly changedCounter = signal(0);
  readonly changed = this.changedCounter.asReadonly();

  overview(employmentId: number): Observable<AbsenceOverview> {
    return this.http.get<AbsenceOverview>(`/api/v1/employments/${employmentId}/absences`);
  }

  createAbsence(employmentId: number, body: SaveAbsenceBody): Observable<unknown> {
    return this.notify(this.http.post(`/api/v1/employments/${employmentId}/absences`, body));
  }

  updateAbsence(id: number, body: SaveAbsenceBody): Observable<unknown> {
    return this.notify(this.http.patch(`/api/v1/absences/${id}`, body));
  }

  deleteAbsence(id: number): Observable<unknown> {
    return this.notify(this.http.delete(`/api/v1/absences/${id}`));
  }

  createBalance(employmentId: number, body: SaveVacationBalanceBody): Observable<unknown> {
    return this.notify(this.http.post(`/api/v1/employments/${employmentId}/vacation-balances`, body));
  }

  updateBalance(id: number, body: SaveVacationBalanceBody): Observable<unknown> {
    return this.notify(this.http.patch(`/api/v1/vacation-balances/${id}`, body));
  }

  deleteBalance(id: number): Observable<unknown> {
    return this.notify(this.http.delete(`/api/v1/vacation-balances/${id}`));
  }

  private notify(request: Observable<unknown>): Observable<unknown> {
    return request.pipe(tap(() => this.changedCounter.update((n) => n + 1)));
  }
}
