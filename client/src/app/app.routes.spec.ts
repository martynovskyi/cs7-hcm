import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter, withComponentInputBinding } from '@angular/router';
import { RouterTestingHarness } from '@angular/router/testing';
import { screen, waitFor } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { expectRequest, signIn } from '../test/helpers';
import { AuthService } from '@/shared/auth.service';
import { routes } from './app.routes';

async function navigate(url: string) {
  TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter(routes, withComponentInputBinding())],
  });
  const harness = await RouterTestingHarness.create();
  const navigation = harness.navigateByUrl(url);
  if (localStorage.getItem('accessToken')) {
    (await expectRequest('/api/v1/accounts/me/permissions')).flush({ permissions: ['account:read', 'role:read'] });
  }
  await navigation;
  document.body.appendChild(harness.routeNativeElement!.closest('div') ?? harness.routeNativeElement!);
  return { harness, router: TestBed.inject(Router) };
}

const accounts = { data: [], total: 0, page: 1, limit: 20 };

describe('app routes', () => {
  it('sends guests to the login page with a return URL', async () => {
    const { router } = await navigate('/settings/iam/accounts');
    expect(router.url).toBe('/login?returnUrl=%2Fsettings%2Fiam%2Faccounts');
    expect(screen.getByRole('button', { name: 'Увійти' })).toBeInTheDocument();
  });

  it('shows the welcome page at / when signed in', async () => {
    signIn({ login: 'test-user' });
    await navigate('/');
    expect(screen.getByRole('heading', { name: 'Головна' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /test-user/ })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Налаштування' })).toBeInTheDocument();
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

  it('opens the first settings section at /settings', async () => {
    signIn({ login: 'test-user' });
    const { harness, router } = await navigate('/');
    await harness.navigateByUrl('/settings');
    expect(router.url).toBe('/settings/iam/accounts');
    expect(screen.getByRole('main')).toHaveClass('full-width');
    (await expectRequest('/api/v1/accounts?page=1&limit=20')).flush(accounts);
    expect(screen.getByRole('heading', { name: 'Користувачі' })).toBeInTheDocument();
    expect(await screen.findByRole('link', { name: 'Користувачі', current: 'page' })).toBeInTheDocument();
  });

  it('sends users without any settings section home', async () => {
    signIn({ login: 'test-user' });
    const { harness, router } = await navigate('/me');
    TestBed.inject(AuthService).permissions.set([]);
    await harness.navigateByUrl('/settings');
    expect(router.url).toBe('/');
  });

  it('renders the roles section', async () => {
    signIn({ login: 'test-user' });
    await navigate('/settings/iam/roles');
    (await expectRequest('/api/v1/roles')).flush([]);
    expect(screen.getByRole('heading', { name: 'Ролі' })).toBeInTheDocument();
  });

  it('opens the people pages from the top bar and by address', async () => {
    signIn({ login: 'test-user' });
    const { harness, router } = await navigate('/');
    TestBed.inject(AuthService).permissions.set(['person:read']);
    await userEvent.click(await screen.findByRole('link', { name: 'Люди' }));
    (await expectRequest('/api/v1/people?page=1&limit=20&sort=full_name&order=asc')).flush(accounts);
    expect(router.url).toBe('/people');
    expect(screen.getByRole('heading', { name: 'Люди' })).toBeInTheDocument();

    await harness.navigateByUrl('/people/7');
    await expectRequest('/api/v1/people/7');

    await harness.navigateByUrl('/people/8/employments');
    await expectRequest('/api/v1/people/8');
    await expectRequest('/api/v1/people/8/employments');

    await harness.navigateByUrl('/people/import');
    expect(await screen.findByRole('heading', { name: 'Імпорт людей' })).toBeInTheDocument();
  });

  it('opens employees and positions in the HR department', async () => {
    signIn({ login: 'test-user' });
    const { harness, router } = await navigate('/');
    TestBed.inject(AuthService).permissions.set(['employment:read', 'position:read']);
    await userEvent.click(await screen.findByRole('link', { name: 'Відділ кадрів' }));
    await expectRequest((req) => req.url === '/api/v1/employments');
    expect(router.url).toBe('/hr/employees');
    expect(screen.getByRole('main')).toHaveClass('full-width');
    expect(screen.getByRole('heading', { name: 'Працівники' })).toBeInTheDocument();

    await userEvent.click(screen.getByRole('link', { name: 'Посади' }));
    await expectRequest('/api/v1/positions');
    expect(router.url).toBe('/hr/positions');
    expect(screen.getByRole('link', { name: 'Відділ кадрів', current: 'page' })).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Головна' })).not.toHaveAttribute('aria-current');
    expect(screen.getByRole('heading', { name: 'Посади' })).toBeInTheDocument();

    await harness.navigateByUrl('/hr/positions/import');
    expect(await screen.findByRole('heading', { name: 'Імпорт посад' })).toBeInTheDocument();
    expect(await screen.findByRole('link', { name: 'Посади', current: 'page' })).toBeInTheDocument();

    TestBed.inject(AuthService).permissions.set(['department:read']);
    await harness.navigateByUrl('/hr');
    expect(router.url).toBe('/hr/departments');
    await expectRequest('/api/v1/departments');
    await harness.navigateByUrl('/hr/departments/import');
    expect(await screen.findByRole('heading', { name: 'Імпорт підрозділів' })).toBeInTheDocument();

    TestBed.inject(AuthService).permissions.set(['position:read']);
    await harness.navigateByUrl('/hr');
    expect(router.url).toBe('/hr/positions');

    await harness.navigateByUrl('/people');
    expect(screen.getByRole('main')).not.toHaveClass('full-width');
  });

  it('passes the :id route param to the account detail page', async () => {
    signIn({ login: 'test-user' });
    await navigate('/settings/iam/accounts/7');
    await expectRequest('/api/v1/accounts/7');
  });

  it('keeps old account links working', async () => {
    signIn({ login: 'test-user' });
    const { harness, router } = await navigate('/accounts/7');
    expect(router.url).toBe('/settings/iam/accounts/7');
    await harness.navigateByUrl('/accounts');
    expect(router.url).toBe('/settings/iam/accounts');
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
