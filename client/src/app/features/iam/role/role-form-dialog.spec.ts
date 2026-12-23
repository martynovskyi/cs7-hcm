import { render, screen, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest } from '../../../../test/helpers';
import { dialogProviders } from '../account/dialog-test-utils';
import { RoleFormDialog, type RoleFormDialogData } from './role-form-dialog';

const permissions = [
  { name: 'role:read', scopes: ['all'] },
  { name: 'person:read', scopes: ['own', 'all'] },
];

async function renderDialog(data: RoleFormDialogData = {}) {
  const { dialogRef, providers } = dialogProviders(data);
  await render(RoleFormDialog, { providers });
  return { dialogRef, user: userEvent.setup() };
}

describe('RoleFormDialog', () => {
  it('creates a role, starting scoped permissions with the narrowest scope', async () => {
    const { dialogRef, user } = await renderDialog();
    expect(screen.getByRole('button', { name: 'Зберегти' })).toBeDisabled();
    (await expectRequest('/api/v1/permissions')).flush(permissions);

    await user.type(await screen.findByRole('textbox', { name: 'Назва' }), 'Editor');
    await user.click(screen.getByRole('checkbox', { name: 'Ролі: Перегляд' }));
    expect(screen.queryByRole('combobox')).not.toBeInTheDocument();
    await user.click(screen.getByRole('checkbox', { name: 'person: Перегляд' }));
    expect(screen.getByRole('combobox', { name: /person: Перегляд/ })).toHaveTextContent('Лише власні дані');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));

    const req = await expectRequest({ method: 'POST', url: '/api/v1/roles' });
    expect(req.request.body).toEqual({
      name: 'Editor',
      permissions: [
        { name: 'role:read', scope: 'all' },
        { name: 'person:read', scope: 'own' },
      ],
    });
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('edits the name, permissions and scope of a role', async () => {
    const { dialogRef, user } = await renderDialog({ roleId: 5 });
    (await expectRequest('/api/v1/permissions')).flush(permissions);
    (await expectRequest('/api/v1/roles/5')).flush({
      id: 5,
      name: 'Editor',
      permissions: [
        { name: 'role:read', scope: 'all' },
        { name: 'person:read', scope: 'own' },
      ],
    });

    expect(await screen.findByRole('textbox', { name: 'Назва' })).toHaveValue('Editor');
    await user.click(screen.getByRole('checkbox', { name: 'Ролі: Перегляд' }));
    await user.click(screen.getByRole('combobox', { name: /person: Перегляд/ }));
    await user.click(await screen.findByRole('option', { name: 'Усі дані' }));
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));

    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/roles/5' });
    expect(req.request.body).toEqual({ name: 'Editor', permissions: [{ name: 'person:read', scope: 'all' }] });
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('arranges permissions by area and operation', async () => {
    await renderDialog();
    (await expectRequest('/api/v1/permissions')).flush([
      { name: 'account:read', scopes: ['all'] },
      { name: 'account:update', scopes: ['all'] },
      { name: 'request:approve', scopes: ['all'] },
    ]);

    const table = await screen.findByRole('table', { name: 'Дозволи' });
    const headers = within(table).getAllByRole('columnheader').map((h) => h.textContent);
    expect(headers).toEqual(['Перегляд', 'Створення', 'Редагування', 'Видалення', 'approve']);
    const row = within(table).getByRole('row', { name: /Користувачі/ });
    expect(within(row).getAllByRole('checkbox')).toHaveLength(2);
    expect(screen.getByRole('checkbox', { name: 'request: approve' })).toBeInTheDocument();
  });

  it('adds read when another operation is chosen', async () => {
    const { user } = await renderDialog();
    (await expectRequest('/api/v1/permissions')).flush([
      { name: 'role:delete', scopes: ['all'] },
      { name: 'role:read', scopes: ['all'] },
    ]);

    await user.click(await screen.findByRole('checkbox', { name: 'Ролі: Видалення' }));
    expect(screen.getByRole('checkbox', { name: 'Ролі: Перегляд' })).toBeChecked();
  });

  it('shows save errors', async () => {
    const { dialogRef, user } = await renderDialog();
    (await expectRequest('/api/v1/permissions')).flush(permissions);
    await user.type(await screen.findByRole('textbox', { name: 'Назва' }), 'Admin');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    (await expectRequest('/api/v1/roles')).flush(...errorResponse(409, 'Роль з такою назвою вже існує'));

    expect(await screen.findByRole('alert')).toHaveTextContent('Роль з такою назвою вже існує');
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('cannot be saved when loading fails', async () => {
    await renderDialog();
    (await expectRequest('/api/v1/permissions')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити дані');
    expect(screen.getByRole('button', { name: 'Зберегти' })).toBeDisabled();
  });
});
