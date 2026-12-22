import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest } from '../../../../test/helpers';
import { dialogProviders } from './dialog-test-utils';
import { EditRolesDialog } from './edit-roles-dialog';

const roles = [
  { id: 1, name: 'admin' },
  { id: 2, name: 'editor' },
  { id: 3, name: 'viewer' },
];

async function renderDialog() {
  const { dialogRef, providers } = dialogProviders({ accountId: 5, currentRoles: ['editor'] });
  await render(EditRolesDialog, { providers });
  return { dialogRef, user: userEvent.setup() };
}

describe('EditRolesDialog', () => {
  it('preselects current roles and saves the new selection', async () => {
    const { dialogRef, user } = await renderDialog();
    expect(screen.getByRole('button', { name: 'Зберегти' })).toBeDisabled();
    (await expectRequest('/api/v1/roles')).flush(roles);

    expect(await screen.findByRole('checkbox', { name: 'editor' })).toBeChecked();
    expect(screen.getByRole('checkbox', { name: 'admin' })).not.toBeChecked();

    await user.click(screen.getByRole('checkbox', { name: 'admin' }));
    await user.click(screen.getByRole('checkbox', { name: 'editor' }));
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));

    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/accounts/5/roles' });
    expect(req.request.body).toEqual({ roleIds: [1] });
    req.flush({ roles: ['admin'] });
    expect(dialogRef.close).toHaveBeenCalledWith(['admin']);
  });

  it('reports a failed role list load', async () => {
    await renderDialog();
    (await expectRequest('/api/v1/roles')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити список ролей');
  });

  it('shows the server error on save', async () => {
    const { user } = await renderDialog();
    (await expectRequest('/api/v1/roles')).flush(roles);
    await user.click(await screen.findByRole('button', { name: 'Зберегти' }));
    (await expectRequest('/api/v1/accounts/5/roles')).flush(...errorResponse(403, 'Недостатньо прав'));
    expect(await screen.findByRole('alert')).toHaveTextContent('Недостатньо прав');
  });
});
