import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { render, screen, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { formatDateTime } from '@/shared/format-date';
import { AccountDetail } from './account-detail';
import type { AccountDetailData } from './account.types';

const account: AccountDetailData = {
  id: 5,
  login: 'ivan.p',
  name: 'Іван',
  surname: null,
  email: 'ivan@example.com',
  status: 'active',
  roles: ['editor'],
  created_at: '2026-01-02T10:00:00Z',
  created_by: 1,
  updated_at: '2026-02-03T11:30:00Z',
  updated_by: 2,
};

async function renderDetail(id: string | undefined, permissions = ['account:read', 'account:update', 'role:read'], userId = 1) {
  signIn({ id: userId, login: 'admin' });
  await render(AccountDetail, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    inputs: id ? { id } : {},
    configureTestBed: withPermissions(permissions),
  });
  return userEvent.setup();
}

function valueOf(label: string): HTMLElement {
  return screen.getByRole('rowheader', { name: label }).nextElementSibling as HTMLElement;
}

describe('AccountDetail', () => {
  it('shows the account attributes', async () => {
    await renderDetail('5');
    (await expectRequest('/api/v1/accounts/5')).flush(account);

    expect(await screen.findByRole('rowheader', { name: 'Логін' })).toBeInTheDocument();
    expect(valueOf('Логін')).toHaveTextContent('ivan.p');
    expect(valueOf('Прізвище')).toHaveTextContent('—');
    expect(valueOf('Статус')).toHaveTextContent('Активний');
    expect(valueOf('Ролі')).toHaveTextContent('editor');
    expect(valueOf('Створено')).toHaveTextContent(`${formatDateTime(account.created_at)} (ID 1)`);
    const breadcrumbs = screen.getByRole('navigation', { name: 'Навігаційний ланцюжок' });
    expect(within(breadcrumbs).getByRole('link', { name: 'Користувачі' })).toHaveAttribute('href', '/settings/iam/accounts');
    expect(within(breadcrumbs).getByText('ivan.p')).toBeInTheDocument();
  });

  it('shows the own profile on /me without admin actions or breadcrumbs', async () => {
    await renderDetail(undefined, []);
    (await expectRequest('/api/v1/accounts/me')).flush({ ...account, roles: [] });

    expect(await screen.findByRole('button', { name: 'Редагувати' })).toBeEnabled();
    expect(screen.queryByRole('button', { name: 'Заблокувати' })).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Ролі' })).not.toBeInTheDocument();
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument();
    expect(valueOf('Ролі')).toHaveTextContent('Ролі не призначено');
  });

  it('reports a missing account with a link back to the list', async () => {
    await renderDetail('99');
    (await expectRequest('/api/v1/accounts/99')).flush(...errorResponse(404));

    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Обліковий запис не знайдено');
    expect(within(alert).getByRole('link', { name: 'До списку' })).toHaveAttribute('href', '/settings/iam/accounts');
  });

  it('reports other load failures', async () => {
    await renderDetail('5');
    (await expectRequest('/api/v1/accounts/5')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити обліковий запис');
  });

  it('disables admin actions without account:update', async () => {
    await renderDetail('5', ['account:read']);
    (await expectRequest('/api/v1/accounts/5')).flush(account);
    for (const name of ['Редагувати', 'Заблокувати', 'Скинути пароль', 'Ролі']) {
      expect(await screen.findByRole('button', { name })).toBeDisabled();
    }
  });

  it('needs role:read to change roles', async () => {
    await renderDetail('5', ['account:read', 'account:update']);
    (await expectRequest('/api/v1/accounts/5')).flush(account);
    expect(await screen.findByRole('button', { name: 'Редагувати' })).toBeEnabled();
    expect(screen.getByRole('button', { name: 'Ролі' })).toBeDisabled();
  });

  it('does not let admins block themselves or change their own roles', async () => {
    await renderDetail('5', ['account:update', 'role:read'], 5);
    (await expectRequest('/api/v1/accounts/5')).flush(account);
    expect(await screen.findByRole('button', { name: 'Заблокувати' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Ролі' })).toBeDisabled();
  });

  it('blocks the account through the confirmation dialog', async () => {
    const user = await renderDetail('5');
    (await expectRequest('/api/v1/accounts/5')).flush(account);
    await user.click(await screen.findByRole('button', { name: 'Заблокувати' }));

    const dialog = await screen.findByRole('dialog');
    await user.type(within(dialog).getByRole('textbox', { name: 'Логін' }), 'ivan.p');
    await user.click(within(dialog).getByRole('button', { name: 'Заблокувати' }));
    (await expectRequest('/api/v1/accounts/5/status')).flush({ status: 'disabled' });

    expect(await screen.findByRole('status')).toHaveTextContent('Статус оновлено');
    expect(valueOf('Статус')).toHaveTextContent('Заблокований');
    expect(screen.getByRole('button', { name: 'Активувати' })).toBeInTheDocument();
  });

  it('activates a blocked account directly', async () => {
    const user = await renderDetail('5');
    (await expectRequest('/api/v1/accounts/5')).flush({ ...account, status: 'disabled' });
    await user.click(await screen.findByRole('button', { name: 'Активувати' }));

    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/accounts/5/status' });
    expect(req.request.body).toEqual({ status: 'active' });
    req.flush({ status: 'active' });

    expect(await screen.findByRole('status')).toHaveTextContent('Статус оновлено');
    expect(valueOf('Статус')).toHaveTextContent('Активний');
  });

  it('shows an activation error that can be dismissed', async () => {
    const user = await renderDetail('5');
    (await expectRequest('/api/v1/accounts/5')).flush({ ...account, status: 'disabled' });
    await user.click(await screen.findByRole('button', { name: 'Активувати' }));
    (await expectRequest('/api/v1/accounts/5/status')).flush(...errorResponse(500));

    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося активувати обліковий запис');
    await user.click(screen.getByRole('button', { name: 'Закрити' }));
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
  });

  it('updates roles from the roles dialog', async () => {
    const user = await renderDetail('5');
    (await expectRequest('/api/v1/accounts/5')).flush(account);
    await user.click(await screen.findByRole('button', { name: 'Ролі' }));
    (await expectRequest('/api/v1/roles')).flush([
      { id: 1, name: 'admin' },
      { id: 2, name: 'editor' },
    ]);
    await user.click(await screen.findByRole('checkbox', { name: 'admin' }));
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    (await expectRequest('/api/v1/accounts/5/roles')).flush({ roles: ['admin', 'editor'] });

    expect(await screen.findByRole('status')).toHaveTextContent('Ролі оновлено');
    expect(valueOf('Ролі')).toHaveTextContent('admineditor');
  });

  it('confirms a password reset', async () => {
    const user = await renderDetail('5');
    (await expectRequest('/api/v1/accounts/5')).flush(account);
    await user.click(await screen.findByRole('button', { name: 'Скинути пароль' }));
    await user.type(await screen.findByLabelText('Новий пароль'), 'newpass1');
    await user.type(screen.getByLabelText('Підтвердження пароля'), 'newpass1');
    await user.click(screen.getByRole('button', { name: 'Скинути' }));
    (await expectRequest('/api/v1/accounts/5/password')).flush({});

    expect(await screen.findByRole('status')).toHaveTextContent('Пароль оновлено');
  });

  it('reloads the account after editing', async () => {
    const user = await renderDetail('5');
    (await expectRequest('/api/v1/accounts/5')).flush(account);
    await user.click(await screen.findByRole('button', { name: 'Редагувати' }));
    const surname = await screen.findByRole('textbox', { name: 'Прізвище' });
    await user.type(surname, 'Петренко');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    (await expectRequest({ method: 'PATCH', url: '/api/v1/accounts/5' })).flush({});

    (await expectRequest({ method: 'GET', url: '/api/v1/accounts/5' })).flush({ ...account, surname: 'Петренко' });
    expect(await screen.findByRole('status')).toHaveTextContent('Обліковий запис оновлено');
    expect(await screen.findByText('Петренко')).toBeInTheDocument();
  });
});
