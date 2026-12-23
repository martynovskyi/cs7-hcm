import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, defer, finalize, firstValueFrom, from, map, of, shareReplay, tap } from 'rxjs';

export interface Tokens {
  accessToken: string;
  refreshToken: string;
}

export interface CurrentUser {
  id: number | undefined;
  login: string;
  mustChangePassword: boolean;
}

const ACCESS_KEY = 'accessToken';
const REFRESH_KEY = 'refreshToken';
const REFRESH_LOCK = 'auth-refresh';

export function decodeToken(accessToken: string): CurrentUser {
  try {
    const part = accessToken.split('.')[1] ?? '';
    const payload = JSON.parse(atob(part.replace(/-/g, '+').replace(/_/g, '/'))) as {
      sub?: string;
      login?: string;
      mustChangePassword?: boolean;
    };
    return {
      id: payload.sub ? Number(payload.sub) : undefined,
      login: payload.login ?? '',
      mustChangePassword: payload.mustChangePassword ?? false,
    };
  } catch {
    return { id: undefined, login: '', mustChangePassword: false };
  }
}

function loadStoredTokens(): Tokens | null {
  const accessToken = localStorage.getItem(ACCESS_KEY);
  const refreshToken = localStorage.getItem(REFRESH_KEY);
  return accessToken && refreshToken ? { accessToken, refreshToken } : null;
}

// Holds the session (JWT pair in localStorage) and exposes the decoded current user as signals.
// Auth endpoints are called without the auth interceptor's Bearer/refresh handling (it skips /api/v1/auth/).
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private refreshInFlight: Observable<boolean> | null = null;
  private permissionsInFlight: Observable<void> | null = null;

  readonly tokens = signal<Tokens | null>(loadStoredTokens());
  readonly user = computed(() => {
    const tokens = this.tokens();
    return tokens ? decodeToken(tokens.accessToken) : null;
  });
  // What the UI offers; the server checks every request itself. Loaded by authGuard and after each
  // token refresh, so that role changes show up without signing in again.
  readonly permissions = signal<readonly string[]>([]);
  readonly isLoggedIn = computed(() => this.tokens() !== null);

  hasPermission(permission: string): boolean {
    return this.permissions().includes(permission);
  }

  // Never fails: without an answer the previous permissions stay. Concurrent callers share one request.
  loadPermissions(): Observable<void> {
    if (this.permissionsInFlight) return this.permissionsInFlight;
    const accountId = this.user()?.id;
    const load: Observable<void> = this.http.get<{ permissions: string[] }>('/api/v1/accounts/me/permissions').pipe(
      tap(({ permissions }) => {
        // Someone else may have signed in meanwhile.
        if (this.isLoggedIn() && this.user()?.id === accountId) this.permissions.set(permissions);
      }),
      map(() => undefined),
      catchError(() => of(undefined)),
      finalize(() => {
        if (this.permissionsInFlight === load) this.permissionsInFlight = null;
      }),
      shareReplay(1),
    );
    this.permissionsInFlight = load;
    return load;
  }

  login(login: string, password: string): Observable<void> {
    return this.http.post<Tokens>('/api/v1/auth/login', { login, password }).pipe(
      map((tokens) => {
        this.setTokens(tokens);
      }),
    );
  }

  // Exchanges the refresh token for a new pair. Concurrent callers share one request. A refresh token
  // works only once, so tabs take turns (where Web Locks exist: HTTPS or localhost) and reuse the
  // pair another tab has just fetched.
  refresh(): Observable<boolean> {
    if (!this.tokens()) return of(false);
    const locks = (navigator as Partial<Navigator>).locks;
    const exchange = defer(() => this.exchangeRefreshToken());
    this.refreshInFlight ??= (
      locks ? defer(() => from(locks.request(REFRESH_LOCK, () => firstValueFrom(exchange)))) : exchange
    ).pipe(
      tap((refreshed) => {
        if (refreshed) this.loadPermissions().subscribe();
      }),
      finalize(() => {
        this.refreshInFlight = null;
      }),
      shareReplay(1),
    );
    return this.refreshInFlight;
  }

  private exchangeRefreshToken(): Observable<boolean> {
    if (this.adoptStoredTokens()) return of(true);
    const current = this.tokens();
    if (!current) return of(false);
    return this.http.post<Tokens>('/api/v1/auth/refresh', { refreshToken: current.refreshToken }).pipe(
      map((tokens) => {
        this.setTokens(tokens);
        return true;
      }),
      catchError(() => of(this.adoptStoredTokens())),
    );
  }

  // Takes over a newer pair stored by another tab, unless that tab signed in as someone else.
  private adoptStoredTokens(): boolean {
    const current = this.tokens();
    const stored = loadStoredTokens();
    if (!current || !stored || stored.refreshToken === current.refreshToken) return false;
    if (decodeToken(stored.accessToken).id !== decodeToken(current.accessToken).id) return false;
    this.tokens.set(stored);
    return true;
  }

  logout(): void {
    const refreshToken = this.tokens()?.refreshToken;
    if (refreshToken) {
      this.http.post('/api/v1/auth/logout', { refreshToken }).subscribe({ error: () => undefined });
    }
    localStorage.removeItem(ACCESS_KEY);
    localStorage.removeItem(REFRESH_KEY);
    this.tokens.set(null);
    this.permissions.set([]);
    this.permissionsInFlight = null;
    void this.router.navigateByUrl('/login');
  }

  private setTokens(tokens: Tokens): void {
    localStorage.setItem(ACCESS_KEY, tokens.accessToken);
    localStorage.setItem(REFRESH_KEY, tokens.refreshToken);
    this.tokens.set(tokens);
  }
}
