import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { expectRequest, signIn, withPermissions } from '../../test/helpers';
import { AuthService } from '@/shared/auth.service';
import { APP_VERSION } from '@/shared/app-version';
import { NAV_ITEMS } from './nav-items';
import { TopBar } from './top-bar';

async function renderTopBar({ permissions = ['account:read', 'account:create'], isMobile = false } = {}) {
  signIn({ id: 1, login: 'test-user' });
  const { fixture } = await render(TopBar, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    inputs: { isMobile },
    configureTestBed: withPermissions(permissions),
  });
  // Logging out opens /login, which has no route here.
  vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
  const logout = vi.spyOn(TestBed.inject(AuthService), 'logout');
  return { fixture, logout, user: userEvent.setup() };
}

describe('TopBar', () => {
  const navItems = [...NAV_ITEMS];

  afterEach(() => {
    NAV_ITEMS.splice(0, NAV_ITEMS.length, ...navItems);
  });

  it('shows the user, the version and navigation on desktop', async () => {
    await renderTopBar({ permissions: ['person:read'] });
    expect(screen.getByRole('button', { name: /test-user/ })).toBeInTheDocument();
    expect(screen.getByText(`v${APP_VERSION}`)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Головна' })).toHaveAttribute('href', '/');
    expect(screen.getByRole('link', { name: 'Люди' })).toHaveAttribute('href', '/people');
  });

  it('disables navigation the user has no permission for', async () => {
    await renderTopBar({ permissions: [] });
    expect(screen.getByRole('button', { name: 'Люди' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Відділ кадрів' })).toBeDisabled();
  });

  it.each(['employment:read', 'position:read'])('opens the HR department with %s alone', async (permission) => {
    await renderTopBar({ permissions: [permission] });
    expect(screen.getByRole('link', { name: 'Відділ кадрів' })).toHaveAttribute('href', '/hr');
  });

  it('opens settings when the user may see at least one section', async () => {
    await renderTopBar({ permissions: ['role:read'] });
    expect(screen.getByRole('link', { name: 'Налаштування' })).toHaveAttribute('href', '/settings');
  });

  it('disables settings when the user may see no section', async () => {
    await renderTopBar({ permissions: [] });
    expect(screen.getByRole('button', { name: 'Налаштування' })).toBeDisabled();
  });

  it('has no menu button on mobile when there is nothing to navigate to', async () => {
    NAV_ITEMS.length = 0;
    await renderTopBar({ isMobile: true });
    expect(screen.queryByRole('button', { name: 'Меню' })).not.toBeInTheDocument();
  });

  it('collapses navigation into a menu button on mobile', async () => {
    const { fixture, user } = await renderTopBar({ isMobile: true });
    const menuClick = vi.fn();
    fixture.componentInstance.menuClick.subscribe(menuClick);

    expect(screen.queryByRole('link', { name: 'Люди' })).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Меню' }));
    expect(menuClick).toHaveBeenCalled();
  });

  it('logs out from the user menu', async () => {
    const { logout, user } = await renderTopBar();
    await user.click(screen.getByRole('button', { name: /test-user/ }));
    await user.click(await screen.findByRole('menuitem', { name: /Вийти/ }));
    expect(logout).toHaveBeenCalled();
  });

  it('logs out after a successful password change', async () => {
    const { logout, user } = await renderTopBar();
    await user.click(screen.getByRole('button', { name: /test-user/ }));
    await user.click(await screen.findByRole('menuitem', { name: /Змінити пароль/ }));
    await user.type(await screen.findByLabelText('Поточний пароль'), 'oldpass1');
    await user.type(screen.getByLabelText('Новий пароль'), 'newpass1');
    await user.type(screen.getByLabelText('Підтвердження пароля'), 'newpass1');
    await user.click(screen.getByRole('button', { name: 'Змінити' }));
    (await expectRequest('/api/v1/accounts/me/password')).flush({});

    await vi.waitFor(() => expect(logout).toHaveBeenCalled());
  });

  it('does not log out when the password dialog is cancelled', async () => {
    const { logout, user } = await renderTopBar();
    await user.click(screen.getByRole('button', { name: /test-user/ }));
    await user.click(await screen.findByRole('menuitem', { name: /Змінити пароль/ }));
    await user.click(await screen.findByRole('button', { name: 'Скасувати' }));
    expect(logout).not.toHaveBeenCalled();
  });
});
