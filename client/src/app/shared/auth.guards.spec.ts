import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter, type ActivatedRouteSnapshot, type RouterStateSnapshot, type UrlTree } from '@angular/router';
import { type Observable, isObservable } from 'rxjs';
import { signIn } from '../../test/helpers';
import { authGuard, guestGuard } from './auth.guards';
import { AuthService } from './auth.service';

function run(guard: typeof authGuard, url: string) {
  TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
  const result = TestBed.runInInjectionContext(() => guard({} as ActivatedRouteSnapshot, { url } as RouterStateSnapshot));
  const router = TestBed.inject(Router);
  return result === true ? true : router.serializeUrl(result as UrlTree);
}

describe('authGuard', () => {
  function runSignedIn() {
    signIn({ id: 1, login: 'u' });
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
    const result = TestBed.runInInjectionContext(() =>
      authGuard({} as ActivatedRouteSnapshot, { url: '/accounts' } as RouterStateSnapshot),
    );
    expect(isObservable(result)).toBe(true);
    const settled = vi.fn();
    (result as Observable<boolean | UrlTree>).subscribe(settled);
    const auth = TestBed.inject(AuthService);
    const request = TestBed.inject(HttpTestingController).expectOne('/api/v1/accounts/me/permissions');
    return { settled, auth, request };
  }

  it('lets signed-in users through once their permissions are loaded', () => {
    const { settled, auth, request } = runSignedIn();
    expect(settled).not.toHaveBeenCalled();

    request.flush({ permissions: ['account:read'] });
    expect(settled).toHaveBeenCalledWith(true);
    expect(auth.hasPermission('account:read')).toBe(true);
  });

  it('sends users whose session has ended to /login', () => {
    const { settled, auth, request } = runSignedIn();
    auth.tokens.set(null);
    request.flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(TestBed.inject(Router).serializeUrl(settled.mock.calls[0]![0] as UrlTree)).toBe('/login?returnUrl=%2Faccounts');
  });

  it('sends guests to /login, remembering where they were going', () => {
    expect(run(authGuard, '/accounts/5')).toBe('/login?returnUrl=%2Faccounts%2F5');
  });

  it('omits returnUrl for the home page', () => {
    expect(run(authGuard, '/')).toBe('/login');
  });
});

describe('guestGuard', () => {
  it('allows guests', () => {
    expect(run(guestGuard, '/login')).toBe(true);
  });

  it('sends signed-in users home', () => {
    signIn({ login: 'u' });
    expect(run(guestGuard, '/login')).toBe('/');
  });
});
