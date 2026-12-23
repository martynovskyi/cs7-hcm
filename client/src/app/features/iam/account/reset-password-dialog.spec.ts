import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest } from '../../../../test/helpers';
import { dialogProviders } from './dialog-test-utils';
import { ResetPasswordDialog } from './reset-password-dialog';

async function renderDialog() {
  const { dialogRef, providers } = dialogProviders({ accountId: 5 });
  await render(ResetPasswordDialog, { providers });
  return { dialogRef, user: userEvent.setup() };
}

describe('ResetPasswordDialog', () => {
  it('resets the password', async () => {
    const { dialogRef, user } = await renderDialog();
    await user.type(screen.getByLabelText('Новий пароль'), 'newpass1');
    await user.type(screen.getByLabelText('Підтвердження пароля'), 'newpass1');
    await user.click(screen.getByRole('button', { name: 'Скинути' }));

    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/accounts/5/password' });
    expect(req.request.body).toEqual({ password: 'newpass1' });
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('flags and rejects mismatched passwords without calling the server', async () => {
    const { dialogRef, user } = await renderDialog();
    await user.type(screen.getByLabelText('Новий пароль'), 'newpass1');
    await user.type(screen.getByLabelText('Підтвердження пароля'), 'other');
    expect(screen.getByLabelText('Підтвердження пароля')).toHaveAttribute('aria-invalid', 'true');

    await user.click(screen.getByRole('button', { name: 'Скинути' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Паролі не збігаються');
    expect(dialogRef.close).not.toHaveBeenCalled();
  });

  it('shows the server error', async () => {
    const { user } = await renderDialog();
    await user.click(screen.getByRole('button', { name: 'Скинути' }));
    (await expectRequest('/api/v1/accounts/5/password')).flush(...errorResponse(400, 'Пароль занадто слабкий'));
    expect(await screen.findByRole('alert')).toHaveTextContent('Пароль занадто слабкий');
  });
});
