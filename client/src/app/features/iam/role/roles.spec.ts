import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { render, screen, waitFor } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { Roles } from './roles';

const roles = [
  { id: 1, name: 'Admin' },
  { id: 2, name: 'Editor' },
];

async function renderRoles(permissions = ['role:read', 'role:create', 'role:update', 'role:delete']) {
  signIn({ id: 1, login: 'admin' });
  await render(Roles, {
    providers: [provideHttpClient(), provideHttpClientTesting()],
    configureTestBed: withPermissions(permissions),
  });
  return userEvent.setup();
}

describe('Roles', () => {
  it('lists roles and disables what the user may not do', async () => {
    await renderRoles(['role:read']);
    (await expectRequest('/api/v1/roles')).flush(roles);

    expect(await screen.findByRole('cell', { name: 'Editor' })).toBeInTheDocument();
    for (const name of ['Створити', 'Редагувати Editor', 'Видалити Editor']) {
      expect(screen.getByRole('button', { name })).toBeDisabled();
    }
  });

  it('reports a failed load', async () => {
    await renderRoles();
    (await expectRequest('/api/v1/roles')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити список');
  });

  it('opens the create and edit dialogs', async () => {
    const user = await renderRoles();
    (await expectRequest('/api/v1/roles')).flush(roles);

    await user.click(await screen.findByRole('button', { name: 'Редагувати Editor' }));
    await expectRequest('/api/v1/roles/2');
    expect(await screen.findByRole('heading', { name: 'Редагувати роль' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Скасувати' }));

    await user.click(await screen.findByRole('button', { name: 'Створити' }));
    expect(await screen.findByRole('heading', { name: 'Нова роль' })).toBeInTheDocument();
  });

  it('deletes a role after confirmation and reloads the list', async () => {
    const user = await renderRoles();
    (await expectRequest('/api/v1/roles')).flush(roles);

    await user.click(await screen.findByRole('button', { name: 'Видалити Editor' }));
    expect(await screen.findByRole('dialog')).toHaveTextContent('Роль Editor буде видалено назавжди.');
    await user.click(screen.getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url: '/api/v1/roles/2' })).flush(null);

    (await expectRequest({ method: 'GET', url: '/api/v1/roles' })).flush([roles[0]]);
    expect(await screen.findByRole('cell', { name: 'Admin' })).toBeInTheDocument();
    expect(screen.queryByRole('cell', { name: 'Editor' })).not.toBeInTheDocument();
  });

  it('keeps the dialog open when a role is still in use', async () => {
    const user = await renderRoles();
    (await expectRequest('/api/v1/roles')).flush(roles);
    await user.click(await screen.findByRole('button', { name: 'Видалити Editor' }));
    await user.click(await screen.findByRole('button', { name: 'Видалити' }));
    (await expectRequest('/api/v1/roles/2')).flush(...errorResponse(409, 'Роль призначено користувачам'));

    expect(await screen.findByRole('alert')).toHaveTextContent('Роль призначено користувачам');
    await user.click(screen.getByRole('button', { name: 'Скасувати' }));
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });
});
