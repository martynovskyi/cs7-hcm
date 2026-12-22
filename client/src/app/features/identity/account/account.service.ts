import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { type Observable, tap } from 'rxjs';
import type { AccountDetailData, AccountStatus, AccountsPage, Role } from './account.types';

export interface AccountListQuery {
  page: number; // 1-based
  limit: number;
  search: string;
}

export interface CreateAccountBody {
  login: string;
  password: string;
  email?: string;
  name?: string;
  surname?: string;
}

export type UpdateAccountBody = Partial<Pick<CreateAccountBody, 'email' | 'name' | 'surname'>>;

// HTTP access to /api/v1/accounts and /api/v1/roles. `changed` ticks after any create/update so
// lists elsewhere (e.g. the accounts page when an account is created from the top bar) can reload.
@Injectable({ providedIn: 'root' })
export class AccountService {
  private readonly http = inject(HttpClient);
  private readonly changedCounter = signal(0);
  readonly changed = this.changedCounter.asReadonly();

  list({ page, limit, search }: AccountListQuery): Observable<AccountsPage> {
    let params = new HttpParams().set('page', page).set('limit', limit);
    if (search) params = params.set('search', search);
    return this.http.get<AccountsPage>('/api/v1/accounts', { params });
  }

  get(id: number): Observable<AccountDetailData> {
    return this.http.get<AccountDetailData>(`/api/v1/accounts/${id}`);
  }

  getMe(): Observable<AccountDetailData> {
    return this.http.get<AccountDetailData>('/api/v1/accounts/me');
  }

  create(body: CreateAccountBody): Observable<unknown> {
    return this.http.post('/api/v1/accounts', body).pipe(tap(() => this.notifyChanged()));
  }

  update(id: number, body: UpdateAccountBody): Observable<unknown> {
    return this.http.patch(`/api/v1/accounts/${id}`, body).pipe(tap(() => this.notifyChanged()));
  }

  updateMe(body: UpdateAccountBody): Observable<unknown> {
    return this.http.patch('/api/v1/accounts/me', body).pipe(tap(() => this.notifyChanged()));
  }

  setStatus(id: number, status: AccountStatus): Observable<{ status?: AccountStatus }> {
    return this.http
      .patch<{ status?: AccountStatus }>(`/api/v1/accounts/${id}/status`, { status })
      .pipe(tap(() => this.notifyChanged()));
  }

  resetPassword(id: number, password: string): Observable<unknown> {
    return this.http.patch(`/api/v1/accounts/${id}/password`, { password });
  }

  changeMyPassword(currentPassword: string, password: string): Observable<unknown> {
    return this.http.patch('/api/v1/accounts/me/password', { currentPassword, password });
  }

  setRoles(id: number, roleIds: number[]): Observable<{ roles?: string[] }> {
    return this.http.patch<{ roles?: string[] }>(`/api/v1/accounts/${id}/roles`, { roleIds });
  }

  listRoles(): Observable<Role[]> {
    return this.http.get<Role[]>('/api/v1/roles');
  }

  private notifyChanged(): void {
    this.changedCounter.update((n) => n + 1);
  }
}
