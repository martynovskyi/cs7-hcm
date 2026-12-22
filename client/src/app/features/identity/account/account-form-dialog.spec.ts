import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest } from '../../../../test/helpers';
import { AccountFormDialog, type AccountFormDialogData } from './account-form-dialog';
import { dialogProviders } from './dialog-test-utils';

async function renderDialog(data: AccountFormDialogData = {}) {
  const { dialogRef, providers } = dialogProviders(data);
  await render(AccountFormDialog, { providers });
  return { dialogRef, user: userEvent.setup() };
}

const account = { id: 5, login: 'ivan.p', email: null, name: 'Іван', surname: null };

describe('AccountFormDialog', () => {
  it('creates an account, sending only filled optional fields', async () => {
    const { dialogRef, user } = await renderDialog();
    expect(screen.getByRole('heading', { name: 'Новий користувач' })).toBeInTheDocument();

    await user.type(screen.getByRole('textbox', { name: 'Логін' }), 'new.user');
    await user.type(screen.getByLabelText('Пароль'), 'pass1234');
    await user.type(screen.getByRole('textbox', { name: "Ім'я" }), 'Олена');
    await user.click(screen.getByRole('button', { name: 'Створити' }));

    const req = await expectRequest({ method: 'POST', url: '/api/v1/accounts' });
    expect(req.request.body).toEqual({ login: 'new.user', password: 'pass1234', name: 'Олена' });
    expect(dialogRef.disableClose).toBe(true);
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('edits an account with the login locked and no password field', async () => {
    const { dialogRef, user } = await renderDialog({ account });
    expect(screen.getByRole('heading', { name: 'Редагувати користувача' })).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Логін' })).toHaveValue('ivan.p');
    expect(screen.getByRole('textbox', { name: 'Логін' })).toBeDisabled();
    expect(screen.queryByLabelText('Пароль')).not.toBeInTheDocument();

    await user.type(screen.getByRole('textbox', { name: 'Прізвище' }), 'Петренко');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));

    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/accounts/5' });
    expect(req.request.body).toEqual({ name: 'Іван', surname: 'Петренко' });
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('edits the own profile through /accounts/me', async () => {
    const { user } = await renderDialog({ account, self: true });
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    await expectRequest({ method: 'PATCH', url: '/api/v1/accounts/me' });
  });

  it('shows the server error and stays open', async () => {
    const { dialogRef, user } = await renderDialog();
    await user.click(screen.getByRole('button', { name: 'Створити' }));
    (await expectRequest('/api/v1/accounts')).flush(...errorResponse(409, 'Логін вже зайнятий'));

    expect(await screen.findByRole('alert')).toHaveTextContent('Логін вже зайнятий');
    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(dialogRef.disableClose).toBe(false);
  });

  it('falls back to a generic message', async () => {
    const { user } = await renderDialog({ account });
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    (await expectRequest('/api/v1/accounts/5')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося оновити обліковий запис');
  });

  it('closes without saving on cancel', async () => {
    const { dialogRef, user } = await renderDialog();
    await user.click(screen.getByRole('button', { name: 'Скасувати' }));
    expect(dialogRef.close).toHaveBeenCalledWith();
  });
});
