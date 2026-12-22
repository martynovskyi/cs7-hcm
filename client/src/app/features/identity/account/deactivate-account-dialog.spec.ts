import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest } from '../../../../test/helpers';
import { DeactivateAccountDialog } from './deactivate-account-dialog';
import { dialogProviders } from './dialog-test-utils';

async function renderDialog() {
  const { dialogRef, providers } = dialogProviders({ accountId: 5, login: 'ivan.p' });
  await render(DeactivateAccountDialog, { providers });
  return { dialogRef, user: userEvent.setup() };
}

describe('DeactivateAccountDialog', () => {
  it('enables blocking only once the login is retyped', async () => {
    const { dialogRef, user } = await renderDialog();
    const submit = screen.getByRole('button', { name: 'Заблокувати' });
    expect(submit).toBeDisabled();

    await user.type(screen.getByRole('textbox', { name: 'Логін' }), 'ivan.');
    expect(submit).toBeDisabled();
    await user.type(screen.getByRole('textbox', { name: 'Логін' }), 'p');
    expect(submit).toBeEnabled();
    await user.click(submit);

    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/accounts/5/status' });
    expect(req.request.body).toEqual({ status: 'disabled' });
    req.flush({ status: 'disabled' });
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('shows the server error', async () => {
    const { user } = await renderDialog();
    await user.type(screen.getByRole('textbox', { name: 'Логін' }), 'ivan.p');
    await user.click(screen.getByRole('button', { name: 'Заблокувати' }));
    (await expectRequest('/api/v1/accounts/5/status')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося заблокувати обліковий запис');
  });
});
