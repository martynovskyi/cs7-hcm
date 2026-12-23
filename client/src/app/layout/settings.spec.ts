import { provideRouter } from '@angular/router';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { render, screen, within } from '@testing-library/angular';
import { signIn, withPermissions } from '../../test/helpers';
import { Settings } from './settings';

async function renderSettings(permissions: string[]) {
  signIn({ id: 1, login: 'test-user' });
  await render(Settings, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    configureTestBed: withPermissions(permissions),
  });
}

describe('Settings', () => {
  it('links to the sections in their group', async () => {
    await renderSettings(['account:read', 'role:read']);
    expect(screen.getByRole('heading', { name: 'Налаштування' })).toBeInTheDocument();
    const group = screen.getByRole('navigation', { name: 'Керування доступом' });
    expect(within(group).getByRole('link', { name: 'Користувачі' })).toHaveAttribute('href', '/settings/iam/accounts');
    expect(within(group).getByRole('link', { name: 'Ролі' })).toHaveAttribute('href', '/settings/iam/roles');
  });

  it('hides sections the user may not open, and groups left empty', async () => {
    await renderSettings(['role:read']);
    expect(screen.getAllByRole('link')).toHaveLength(1);
  });

  it('shows no groups without permissions', async () => {
    await renderSettings([]);
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument();
  });
});
