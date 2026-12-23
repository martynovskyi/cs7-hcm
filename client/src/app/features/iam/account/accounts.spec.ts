import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { MatPaginatorIntl } from '@angular/material/paginator';
import { UkPaginatorIntl } from '@/shared/uk-paginator-intl';
import { render, screen, waitFor, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { AccountService } from './account.service';
import { Accounts } from './accounts';
import type { AccountsPage } from './account.types';

const page: AccountsPage = {
  data: [
    { id: 1, login: 'admin', email: 'admin@example.com', name: 'Адмін', surname: null, status: 'active' },
    { id: 2, login: 'ivan.p', email: null, name: null, surname: 'Петренко', status: 'disabled' },
  ],
  total: 45,
  page: 1,
  limit: 20,
};

async function renderAccounts(permissions = ['account:read', 'account:create', 'account:update']) {
  signIn({ id: 1, login: 'admin' });
  await render(Accounts, {
    configureTestBed: withPermissions(permissions),
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      provideRouter([]),
      { provide: MatPaginatorIntl, useClass: UkPaginatorIntl },
    ],
  });
  const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
  return { navigate, user: userEvent.setup() };
}

describe('Accounts', () => {
  it('lists the first page of accounts', async () => {
    await renderAccounts();
    (await expectRequest('/api/v1/accounts?page=1&limit=20')).flush(page);

    const row = (await screen.findByRole('cell', { name: 'admin@example.com' })).closest('tr')!;
    expect(within(row).getByText('Активний')).toBeInTheDocument();
    const second = screen.getByRole('cell', { name: 'ivan.p' }).closest('tr')!;
    expect(within(second).getAllByText('—')).toHaveLength(2);
    expect(within(second).getByText('Заблокований')).toBeInTheDocument();
    expect(screen.getByText('1–20 з 45')).toBeInTheDocument();
  });

  it('opens an account on row click', async () => {
    const { navigate, user } = await renderAccounts();
    (await expectRequest('/api/v1/accounts?page=1&limit=20')).flush(page);
    await user.click(await screen.findByRole('cell', { name: 'ivan.p' }));
    expect(navigate).toHaveBeenCalledWith(['/settings/iam/accounts', 2]);
  });

  it('searches after typing stops and resets to the first page', async () => {
    const { user } = await renderAccounts();
    (await expectRequest('/api/v1/accounts?page=1&limit=20')).flush(page);
    await user.click(await screen.findByRole('button', { name: 'Наступна сторінка' }));
    (await expectRequest('/api/v1/accounts?page=2&limit=20')).flush({ ...page, page: 2 });

    await user.type(screen.getByPlaceholderText("Пошук за логіном, ім'ям або прізвищем"), 'iv');

    (await expectRequest('/api/v1/accounts?page=1&limit=20&search=iv')).flush(page);
    TestBed.inject(HttpTestingController).expectNone((req) => req.urlWithParams.endsWith('search=i'));
  });

  it('changes the page size', async () => {
    const { user } = await renderAccounts();
    (await expectRequest('/api/v1/accounts?page=1&limit=20')).flush(page);
    await user.click(await screen.findByRole('combobox'));
    await user.click(await screen.findByRole('option', { name: '50' }));
    await expectRequest('/api/v1/accounts?page=1&limit=50');
  });

  it('shows an error when the list fails to load', async () => {
    await renderAccounts();
    (await expectRequest('/api/v1/accounts?page=1&limit=20')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити список');
  });

  it('disables create and edit without account:create and account:update', async () => {
    await renderAccounts(['account:read']);
    (await expectRequest('/api/v1/accounts?page=1&limit=20')).flush(page);
    expect(screen.getByRole('button', { name: 'Створити' })).toBeDisabled();
    expect(await screen.findByRole('button', { name: 'Редагувати admin' })).toBeDisabled();
  });

  it('opens the edit dialog without opening the row', async () => {
    const { navigate, user } = await renderAccounts();
    (await expectRequest('/api/v1/accounts?page=1&limit=20')).flush(page);
    await user.click(await screen.findByRole('button', { name: 'Редагувати ivan.p' }));

    expect(await screen.findByRole('heading', { name: 'Редагувати користувача' })).toBeInTheDocument();
    expect(screen.getByRole('textbox', { name: 'Логін' })).toHaveValue('ivan.p');
    expect(navigate).not.toHaveBeenCalled();
  });

  it('opens the create dialog', async () => {
    const { user } = await renderAccounts();
    await user.click(screen.getByRole('button', { name: 'Створити' }));
    expect(await screen.findByRole('heading', { name: 'Новий користувач' })).toBeInTheDocument();
  });

  it('reloads when an account changes elsewhere', async () => {
    await renderAccounts();
    (await expectRequest('/api/v1/accounts?page=1&limit=20')).flush(page);
    await screen.findByRole('cell', { name: 'ivan.p' });

    TestBed.inject(AccountService).create({ login: 'x', password: 'y' }).subscribe();
    (await expectRequest({ method: 'POST', url: '/api/v1/accounts' })).flush({});

    await waitFor(() => TestBed.inject(HttpTestingController).expectOne('/api/v1/accounts?page=1&limit=20'));
  });
});
