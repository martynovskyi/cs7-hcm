import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, catchError, finalize, map, of, shareReplay } from 'rxjs';

export interface Tokens {
  accessToken: string;
  refreshToken: string;
}

export interface CurrentUser {
  id: number | undefined;
  login: string;
  permissions: string[];
}

const ACCESS_KEY = 'accessToken';
const REFRESH_KEY = 'refreshToken';

export function decodeToken(accessToken: string): CurrentUser {
  try {
    const part = accessToken.split('.')[1] ?? '';
    const payload = JSON.parse(atob(part.replace(/-/g, '+').replace(/_/g, '/'))) as {
      id?: number;
      login?: string;
      permissions?: string[];
    };
    return { id: payload.id, login: payload.login ?? '', permissions: payload.permissions ?? [] };
  } catch {
    return { id: undefined, login: '', permissions: [] };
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

  readonly tokens = signal<Tokens | null>(loadStoredTokens());
  readonly user = computed(() => {
    const tokens = this.tokens();
    return tokens ? decodeToken(tokens.accessToken) : null;
  });
  readonly isLoggedIn = computed(() => this.tokens() !== null);

  hasPermission(permission: string): boolean {
    return this.user()?.permissions.includes(permission) ?? false;
  }

  login(login: string, password: string): Observable<void> {
    return this.http.post<Tokens>('/api/v1/auth/login', { login, password }).pipe(
      map((tokens) => {
        this.setTokens(tokens);
      }),
    );
  }

  // Exchanges the refresh token for a new pair. Concurrent callers share one request.
  refresh(): Observable<boolean> {
    const current = this.tokens();
    if (!current) return of(false);
    this.refreshInFlight ??= this.http
      .post<Tokens>('/api/v1/auth/refresh', { refreshToken: current.refreshToken })
      .pipe(
        map((tokens) => {
          this.setTokens(tokens);
          return true;
        }),
        catchError(() => of(false)),
        finalize(() => {
          this.refreshInFlight = null;
        }),
        shareReplay(1),
      );
    return this.refreshInFlight;
  }

  logout(): void {
    const refreshToken = this.tokens()?.refreshToken;
    if (refreshToken) {
      this.http.post('/api/v1/auth/logout', { refreshToken }).subscribe({ error: () => undefined });
    }
    localStorage.removeItem(ACCESS_KEY);
    localStorage.removeItem(REFRESH_KEY);
    this.tokens.set(null);
    void this.router.navigateByUrl('/login');
  }

  private setTokens(tokens: Tokens): void {
    localStorage.setItem(ACCESS_KEY, tokens.accessToken);
    localStorage.setItem(REFRESH_KEY, tokens.refreshToken);
    this.tokens.set(tokens);
  }
}
