import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter, type ActivatedRouteSnapshot, type RouterStateSnapshot, type UrlTree } from '@angular/router';
import { signIn } from '../../test/helpers';
import { authGuard, guestGuard } from './auth.guards';

function run(guard: typeof authGuard, url: string) {
  TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])] });
  const result = TestBed.runInInjectionContext(() => guard({} as ActivatedRouteSnapshot, { url } as RouterStateSnapshot));
  const router = TestBed.inject(Router);
  return result === true ? true : router.serializeUrl(result as UrlTree);
}

describe('authGuard', () => {
  it('allows signed-in users', () => {
    signIn({ login: 'u' });
    expect(run(authGuard, '/accounts')).toBe(true);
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
