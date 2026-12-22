import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { expectRequest, signIn } from '../../test/helpers';
import { AuthService } from '@/shared/auth.service';
import { APP_VERSION } from '@/shared/app-version';
import { TopBar } from './top-bar';

async function renderTopBar({ permissions = ['identity:read', 'identity:write'], isMobile = false } = {}) {
  signIn({ id: 1, login: 'test-user', permissions });
  const { fixture } = await render(TopBar, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    inputs: { isMobile },
  });
  const router = TestBed.inject(Router);
  const navigateByUrl = vi.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
  const logout = vi.spyOn(TestBed.inject(AuthService), 'logout');
  return { fixture, navigateByUrl, logout, user: userEvent.setup() };
}

describe('TopBar', () => {
  it('shows the user, the version and navigation on desktop', async () => {
    const { navigateByUrl, user } = await renderTopBar();
    expect(screen.getByRole('button', { name: /test-user/ })).toBeInTheDocument();
    expect(screen.getByText(`v${APP_VERSION}`)).toBeInTheDocument();
    expect(screen.getByRole('link', { name: 'Головна' })).toHaveAttribute('href', '/');

    await user.click(screen.getByRole('button', { name: 'Користувачі' }));
    expect(navigateByUrl).toHaveBeenCalledWith('/accounts');
  });

  it('disables navigation the user has no permission for', async () => {
    await renderTopBar({ permissions: [] });
    expect(screen.getByRole('button', { name: 'Користувачі' })).toBeDisabled();
  });

  it('collapses navigation into a menu button on mobile', async () => {
    const { fixture, user } = await renderTopBar({ isMobile: true });
    const menuClick = vi.fn();
    fixture.componentInstance.menuClick.subscribe(menuClick);

    expect(screen.queryByRole('button', { name: 'Користувачі' })).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Меню' }));
    expect(menuClick).toHaveBeenCalled();
  });

  it('opens the create-account dialog from the create menu', async () => {
    const { user } = await renderTopBar();
    await user.click(screen.getByRole('button', { name: 'Створити' }));
    await user.click(await screen.findByRole('menuitem', { name: /Користувач/ }));
    expect(await screen.findByRole('heading', { name: 'Новий користувач' })).toBeInTheDocument();
  });

  it('disables creating accounts without identity:write', async () => {
    const { user } = await renderTopBar({ permissions: ['identity:read'] });
    await user.click(screen.getByRole('button', { name: 'Створити' }));
    expect(await screen.findByRole('menuitem', { name: /Користувач/ })).toBeDisabled();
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
