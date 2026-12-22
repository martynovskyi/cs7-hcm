import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { screen, waitFor } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { expectRequest, signIn } from '../test/helpers';
import { routes } from './app.routes';

async function navigate(url: string) {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter(routes, withComponentInputBinding())],
  });
  const harness = await RouterTestingHarness.create();
  await harness.navigateByUrl(url);
  document.body.appendChild(harness.routeNativeElement!.closest('div') ?? harness.routeNativeElement!);
  return { harness, router: TestBed.inject(Router) };
}

const accounts = { data: [], total: 0, page: 1, limit: 20 };

describe('app routes', () => {
  it('sends guests to the login page with a return URL', async () => {
    const { router } = await navigate('/accounts');
    expect(router.url).toBe('/login?returnUrl=%2Faccounts');
    expect(screen.getByRole('button', { name: 'Увійти' })).toBeInTheDocument();
  });

  it('shows the welcome page at / when signed in', async () => {
    signIn({ login: 'test-user', permissions: [] });
    await navigate('/');
    expect(screen.getByRole('heading', { name: 'Ласкаво просимо до системи документообігу' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /test-user/ })).toBeInTheDocument();
  });

  it('forces a one-time password to be changed, then logs out', async () => {
    signIn({ login: 'master', mustChangePassword: true });
    const { router } = await navigate('/');
    const user = userEvent.setup();
    expect(await screen.findByRole('dialog')).toHaveTextContent('одноразовим паролем');

    await user.keyboard('{Escape}');
    expect(screen.getByRole('dialog')).toBeInTheDocument();

    await user.type(screen.getByLabelText('Поточний пароль'), 'one-time1');
    await user.type(screen.getByLabelText('Новий пароль'), 'newpass1');
    await user.type(screen.getByLabelText('Підтвердження пароля'), 'newpass1');
    await user.click(screen.getByRole('button', { name: 'Змінити' }));
    (await expectRequest('/api/v1/accounts/me/password')).flush(null);

    await waitFor(() => expect(router.url).toBe('/login'));
    expect(localStorage.getItem('accessToken')).toBeNull();
  });

  it('renders the accounts page at /accounts', async () => {
    signIn({ login: 'test-user', permissions: ['identity:read'] });
    await navigate('/accounts');
    (await expectRequest('/api/v1/accounts?page=1&limit=20')).flush(accounts);
    expect(screen.getByRole('heading', { name: 'Користувачі' })).toBeInTheDocument();
  });

  it('passes the :id route param to the account detail page', async () => {
    signIn({ login: 'test-user', permissions: ['identity:read'] });
    await navigate('/accounts/7');
    await expectRequest('/api/v1/accounts/7');
  });

  it('loads the own profile at /me', async () => {
    signIn({ login: 'test-user' });
    await navigate('/me');
    await expectRequest('/api/v1/accounts/me');
  });

  it('keeps signed-in users off /login', async () => {
    signIn({ login: 'test-user' });
    const { router } = await navigate('/login');
    expect(router.url).toBe('/');
  });

  it('redirects unknown paths home', async () => {
    signIn({ login: 'test-user' });
    const { router } = await navigate('/nope');
    expect(router.url).toBe('/');
  });
});
