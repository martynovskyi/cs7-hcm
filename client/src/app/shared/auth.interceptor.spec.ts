import { TestBed } from '@angular/core/testing';
import { HttpClient, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { makeToken, signIn } from '../../test/helpers';
import { authInterceptor } from './auth.interceptor';
import { AuthService } from './auth.service';

function setup() {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(withInterceptors([authInterceptor])), provideHttpClientTesting(), provideRouter([])],
  });
  vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  return { client: TestBed.inject(HttpClient), http: TestBed.inject(HttpTestingController), auth: TestBed.inject(AuthService) };
}

describe('authInterceptor', () => {
  const firstToken = makeToken({ login: 'u', v: 1 });

  beforeEach(() => {
    signIn({ login: 'u', v: 1 } as never);
  });

  it('adds the Bearer token to API requests', () => {
    const { client, http } = setup();
    client.get('/api/v1/accounts').subscribe();
    expect(http.expectOne('/api/v1/accounts').request.headers.get('Authorization')).toBe(`Bearer ${firstToken}`);
  });

  it('leaves auth endpoints and non-API URLs alone', () => {
    const { client, http } = setup();
    client.post('/api/v1/auth/login', {}).subscribe();
    client.get('/assets/x.json').subscribe();
    expect(http.expectOne('/api/v1/auth/login').request.headers.has('Authorization')).toBe(false);
    expect(http.expectOne('/assets/x.json').request.headers.has('Authorization')).toBe(false);
  });

  it('refreshes the token on 401 and retries with the new one', () => {
    const { client, http } = setup();
    const newToken = makeToken({ login: 'u', v: 2 });
    let body: unknown;

    client.get('/api/v1/accounts').subscribe((b) => (body = b));
    http.expectOne('/api/v1/accounts').flush(null, { status: 401, statusText: 'Unauthorized' });
    http.expectOne('/api/v1/auth/refresh').flush({ accessToken: newToken, refreshToken: 'refresh-2' });
    const retry = http.expectOne('/api/v1/accounts');
    expect(retry.request.headers.get('Authorization')).toBe(`Bearer ${newToken}`);
    retry.flush({ ok: true });

    expect(body).toEqual({ ok: true });
  });

  it('refreshes once for concurrent 401s', () => {
    const { client, http } = setup();
    client.get('/api/v1/a').subscribe();
    client.get('/api/v1/b').subscribe();
    http.expectOne('/api/v1/a').flush(null, { status: 401, statusText: 'Unauthorized' });
    http.expectOne('/api/v1/b').flush(null, { status: 401, statusText: 'Unauthorized' });

    http.expectOne('/api/v1/auth/refresh').flush({ accessToken: makeToken({ v: 2 }), refreshToken: 'refresh-2' });

    http.expectOne('/api/v1/a');
    http.expectOne('/api/v1/b');
  });

  it('logs out and passes the 401 on when the refresh fails', () => {
    const { client, http, auth } = setup();
    let status: number | undefined;

    client.get('/api/v1/accounts').subscribe({ error: (e: { status: number }) => (status = e.status) });
    http.expectOne('/api/v1/accounts').flush(null, { status: 401, statusText: 'Unauthorized' });
    http.expectOne('/api/v1/auth/refresh').flush(null, { status: 401, statusText: 'Unauthorized' });
    http.expectOne('/api/v1/auth/logout');

    expect(status).toBe(401);
    expect(auth.isLoggedIn()).toBe(false);
  });

  it('passes other errors through without refreshing', () => {
    const { client, http } = setup();
    let status: number | undefined;
    client.get('/api/v1/accounts').subscribe({ error: (e: { status: number }) => (status = e.status) });
    http.expectOne('/api/v1/accounts').flush(null, { status: 500, statusText: 'Error' });
    http.expectNone('/api/v1/auth/refresh');
    expect(status).toBe(500);
  });
});
