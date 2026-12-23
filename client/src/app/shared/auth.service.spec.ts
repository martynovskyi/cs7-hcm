import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { firstValueFrom } from 'rxjs';
import { makeToken, signIn } from '../../test/helpers';
import { AuthService, decodeToken } from './auth.service';

const PERMISSIONS = '/api/v1/accounts/me/permissions';

function setup() {
  TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
  const router = TestBed.inject(Router);
  const navigate = vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
  return { auth: TestBed.inject(AuthService), http: TestBed.inject(HttpTestingController), navigate };
}

describe('decodeToken', () => {
  it('reads id and login from the JWT payload', () => {
    expect(decodeToken(makeToken({ sub: '3', login: 'admin' }))).toEqual({
      id: 3,
      login: 'admin',
      mustChangePassword: false,
    });
    expect(decodeToken(makeToken({ mustChangePassword: true })).mustChangePassword).toBe(true);
  });

  it('returns an empty user for a malformed token', () => {
    expect(decodeToken('garbage')).toEqual({ id: undefined, login: '', mustChangePassword: false });
  });
});

describe('AuthService', () => {
  it('restores the session from localStorage', () => {
    signIn({ id: 7, login: 'stored' });
    const { auth } = setup();

    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.user()?.login).toBe('stored');
  });

  it('starts signed out without stored tokens', () => {
    const { auth } = setup();
    expect(auth.isLoggedIn()).toBe(false);
    expect(auth.user()).toBeNull();
  });

  it('login stores the returned tokens', () => {
    const { auth, http } = setup();
    const accessToken = makeToken({ login: 'new-user' });

    auth.login('new-user', 'secret').subscribe();
    const req = http.expectOne('/api/v1/auth/login');
    expect(req.request.body).toEqual({ login: 'new-user', password: 'secret' });
    req.flush({ accessToken, refreshToken: 'r2' });

    expect(auth.user()?.login).toBe('new-user');
    expect(localStorage.getItem('accessToken')).toBe(accessToken);
    expect(localStorage.getItem('refreshToken')).toBe('r2');
  });

  it('loads permissions once for concurrent callers', () => {
    signIn({ id: 1, login: 'u' });
    const { auth, http } = setup();
    const done = vi.fn();

    auth.loadPermissions().subscribe(done);
    auth.loadPermissions().subscribe(done);
    http.expectOne(PERMISSIONS).flush({ permissions: ['account:read'] });

    expect(done).toHaveBeenCalledTimes(2);
    expect(auth.hasPermission('account:read')).toBe(true);
    expect(auth.hasPermission('account:update')).toBe(false);
  });

  it('keeps the known permissions when loading them fails', () => {
    signIn({ id: 1, login: 'u' });
    const { auth, http } = setup();
    auth.permissions.set(['account:read']);
    const done = vi.fn();

    auth.loadPermissions().subscribe(done);
    http.expectOne(PERMISSIONS).flush(null, { status: 500, statusText: 'Error' });

    expect(done).toHaveBeenCalledOnce();
    expect(auth.hasPermission('account:read')).toBe(true);
  });

  it('reloads permissions after a token refresh', () => {
    signIn({ id: 1, login: 'u' });
    const { auth, http } = setup();

    auth.refresh().subscribe();
    http.expectOne('/api/v1/auth/refresh').flush({ accessToken: makeToken({ sub: '1' }), refreshToken: 'refresh-2' });
    http.expectOne(PERMISSIONS).flush({ permissions: ['account:update'] });

    expect(auth.hasPermission('account:update')).toBe(true);
  });

  it('does not give the next user the permissions requested for the previous one', () => {
    signIn({ id: 1, login: 'first' });
    const { auth, http } = setup();
    auth.loadPermissions().subscribe();
    const late = http.expectOne(PERMISSIONS);

    auth.logout();
    auth.login('second', 'secret').subscribe();
    http.expectOne('/api/v1/auth/login').flush({ accessToken: makeToken({ sub: '2' }), refreshToken: 'r2' });
    auth.loadPermissions().subscribe();
    late.flush({ permissions: ['account:update'] });
    expect(auth.permissions()).toEqual([]);

    http.expectOne(PERMISSIONS).flush({ permissions: ['account:read'] });
    expect(auth.permissions()).toEqual(['account:read']);
  });

  it('refresh shares one request between concurrent callers', () => {
    signIn({ login: 'u' });
    const { auth, http } = setup();
    const results: boolean[] = [];

    auth.refresh().subscribe((r) => results.push(r));
    auth.refresh().subscribe((r) => results.push(r));
    const req = http.expectOne('/api/v1/auth/refresh');
    expect(req.request.body).toEqual({ refreshToken: 'refresh-1' });
    req.flush({ accessToken: makeToken({ login: 'u2' }), refreshToken: 'refresh-2' });

    expect(results).toEqual([true, true]);
    expect(auth.user()?.login).toBe('u2');
    expect(localStorage.getItem('refreshToken')).toBe('refresh-2');
  });

  it('refresh reports false when the server rejects it', () => {
    signIn({ login: 'u' });
    const { auth, http } = setup();
    let result: boolean | undefined;

    auth.refresh().subscribe((r) => (result = r));
    http.expectOne('/api/v1/auth/refresh').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(result).toBe(false);
  });

  it('refresh reuses the pair another tab has already fetched', () => {
    signIn({ id: 1, login: 'u' });
    const { auth, http } = setup();
    localStorage.setItem('accessToken', makeToken({ sub: '1', login: 'u', v: 2 }));
    localStorage.setItem('refreshToken', 'refresh-2');
    let result: boolean | undefined;

    auth.refresh().subscribe((r) => (result = r));

    http.expectNone('/api/v1/auth/refresh');
    expect(result).toBe(true);
    expect(auth.tokens()?.refreshToken).toBe('refresh-2');
  });

  it('refresh survives losing the race to another tab', () => {
    signIn({ id: 1, login: 'u' });
    const { auth, http } = setup();
    let result: boolean | undefined;

    auth.refresh().subscribe((r) => (result = r));
    const req = http.expectOne('/api/v1/auth/refresh');
    localStorage.setItem('refreshToken', 'refresh-2');
    req.flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(result).toBe(true);
    expect(auth.tokens()?.refreshToken).toBe('refresh-2');
  });

  it('refresh does not switch to another account signed in from another tab', () => {
    signIn({ id: 1, login: 'u' });
    const { auth, http } = setup();
    signIn({ id: 2, login: 'other' });
    localStorage.setItem('refreshToken', 'refresh-other');

    auth.refresh().subscribe();

    expect(http.expectOne('/api/v1/auth/refresh').request.body).toEqual({ refreshToken: 'refresh-1' });
    expect(auth.user()?.login).toBe('u');
  });

  it('refresh takes the cross-tab lock when the browser has one', async () => {
    const request = vi.fn((_name: string, run: () => Promise<boolean>) => run());
    Object.defineProperty(navigator, 'locks', { value: { request }, configurable: true });
    try {
      signIn({ id: 1, login: 'u' });
      const { auth, http } = setup();
      const result = firstValueFrom(auth.refresh());
      http.expectOne('/api/v1/auth/refresh').flush({ accessToken: makeToken({ sub: '1' }), refreshToken: 'refresh-2' });

      expect(await result).toBe(true);
      expect(request).toHaveBeenCalledOnce();
    } finally {
      Reflect.deleteProperty(navigator, 'locks');
    }
  });

  it('logout revokes the refresh token, clears the session and goes to /login', () => {
    signIn({ login: 'u' });
    const { auth, http, navigate } = setup();
    auth.permissions.set(['account:read']);

    auth.logout();

    expect(http.expectOne('/api/v1/auth/logout').request.body).toEqual({ refreshToken: 'refresh-1' });
    expect(auth.isLoggedIn()).toBe(false);
    expect(auth.permissions()).toEqual([]);
    expect(localStorage.getItem('accessToken')).toBeNull();
    expect(navigate).toHaveBeenCalledWith('/login');
  });
});
