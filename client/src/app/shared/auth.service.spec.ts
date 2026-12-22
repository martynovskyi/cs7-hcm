import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { makeToken, signIn } from '../../test/helpers';
import { AuthService, decodeToken } from './auth.service';

function setup() {
  TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
  const router = TestBed.inject(Router);
  const navigate = vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
  return { auth: TestBed.inject(AuthService), http: TestBed.inject(HttpTestingController), navigate };
}

describe('decodeToken', () => {
  it('reads id, login and permissions from the JWT payload', () => {
    expect(decodeToken(makeToken({ id: 3, login: 'admin', permissions: ['identity:read'] }))).toEqual({
      id: 3,
      login: 'admin',
      permissions: ['identity:read'],
    });
  });

  it('returns an empty user for a malformed token', () => {
    expect(decodeToken('garbage')).toEqual({ id: undefined, login: '', permissions: [] });
  });
});

describe('AuthService', () => {
  it('restores the session from localStorage', () => {
    signIn({ id: 7, login: 'stored', permissions: ['identity:write'] });
    const { auth } = setup();

    expect(auth.isLoggedIn()).toBe(true);
    expect(auth.user()?.login).toBe('stored');
    expect(auth.hasPermission('identity:write')).toBe(true);
    expect(auth.hasPermission('identity:read')).toBe(false);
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

  it('logout revokes the refresh token, clears the session and goes to /login', () => {
    signIn({ login: 'u' });
    const { auth, http, navigate } = setup();

    auth.logout();

    expect(http.expectOne('/api/v1/auth/logout').request.body).toEqual({ refreshToken: 'refresh-1' });
    expect(auth.isLoggedIn()).toBe(false);
    expect(localStorage.getItem('accessToken')).toBeNull();
    expect(navigate).toHaveBeenCalledWith('/login');
  });
});
