import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest } from '../../../../test/helpers';
import { ChangePasswordDialog } from './change-password-dialog';
import { dialogProviders } from './dialog-test-utils';

async function renderDialog() {
  const { dialogRef, providers } = dialogProviders();
  await render(ChangePasswordDialog, { providers });
  return { dialogRef, user: userEvent.setup() };
}

describe('ChangePasswordDialog', () => {
  it('changes the own password', async () => {
    const { dialogRef, user } = await renderDialog();
    await user.type(screen.getByLabelText('Поточний пароль'), 'oldpass1');
    await user.type(screen.getByLabelText('Новий пароль'), 'newpass1');
    await user.type(screen.getByLabelText('Підтвердження пароля'), 'newpass1');
    await user.click(screen.getByRole('button', { name: 'Змінити' }));

    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/accounts/me/password' });
    expect(req.request.body).toEqual({ currentPassword: 'oldpass1', password: 'newpass1' });
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('rejects mismatched passwords', async () => {
    const { dialogRef, user } = await renderDialog();
    await user.type(screen.getByLabelText('Новий пароль'), 'newpass1');
    await user.type(screen.getByLabelText('Підтвердження пароля'), 'newpass2');
    expect(screen.getByLabelText('Підтвердження пароля')).toHaveAttribute('aria-invalid', 'true');
    await user.click(screen.getByRole('button', { name: 'Змінити' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Паролі не збігаються');
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('shows the server error, falling back to a generic one', async () => {
    const { user } = await renderDialog();
    await user.click(screen.getByRole('button', { name: 'Змінити' }));
    (await expectRequest('/api/v1/accounts/me/password')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося змінити пароль');
  });
});
