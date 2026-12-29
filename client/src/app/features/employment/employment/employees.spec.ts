import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { MatPaginatorIntl } from '@angular/material/paginator';
import { TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { render, screen, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { UkPaginatorIntl } from '@/shared/uk-paginator-intl';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { Employees } from './employees';
import type { EmploymentsPage } from './employment.types';

function url({ page = 1, status = 'current', sort = 'full_name', order = 'asc' } = {}) {
  return `/api/v1/employments?page=${page}&limit=20&status=${status}&sort=${sort}&order=${order}`;
}

const page: EmploymentsPage = {
  data: [
    {
      id: 10,
      person: { id: 5, surname: 'Петренко', name: 'Іван', patronymic: null },
      positions: [
        { position: { id: 3, name: 'Бухгалтер', status: 'active' }, department: { id: 6, name: 'Бухгалтерія', short_name: null, status: 'active' }, fte: 50, start_date: '2026-01-15', end_date: null, status: 'current' },
        { position: { id: 4, name: 'Юрист', status: 'active' }, department: null, fte: 50, start_date: '2026-02-01', end_date: null, status: 'current' },
        // Not shown: the person does something else now.
        { position: { id: 5, name: 'Водій', status: 'active' }, department: null, fte: 100, start_date: '2026-01-15', end_date: '2026-01-31', status: 'ended' },
      ],
      start_date: '2026-01-15',
      end_date: null,
      status: 'current',
    },
  ],
  total: 21,
  page: 1,
  limit: 20,
};
const ALL = ['person:read', 'employment:read', 'employment:create', 'employment:update', 'employment:delete'];

async function renderEmployees(permissions = ALL) {
  signIn({ id: 1, login: 'admin' });
  await render(Employees, {
    configureTestBed: withPermissions(permissions),
    providers: [
      provideHttpClient(),
      provideHttpClientTesting(),
      provideRouter([]),
      { provide: MatPaginatorIntl, useClass: UkPaginatorIntl },
    ],
  });
  return userEvent.setup();
}

async function choose(user: ReturnType<typeof userEvent.setup>, name: string, action: string) {
  await user.click(await screen.findByRole('button', { name: `Дії: ${name}` }));
  await user.click(await screen.findByRole('menuitem', { name: action }));
}

describe('Employees', () => {
  it('lists current employees with a link to the person', async () => {
    await renderEmployees();
    (await expectRequest(url())).flush(page);
    const link = await screen.findByRole('link', { name: 'Петренко Іван' });
    expect(link).toHaveAttribute('href', '/hr/employees/10');
    const row = within(link.closest('tr')!);
    for (const name of ['Бухгалтер, 50% Бухгалтерія Юрист, 50%', '15.01.2026', '—', 'Працює']) {
      expect(row.getByRole('cell', { name })).toBeInTheDocument();
    }
  });

  it('shortens the department if it has a short name', async () => {
    await renderEmployees();
    const [first] = page.data;
    const department = { id: 6, name: 'Бухгалтерія', short_name: 'БУХ', status: 'active' };
    (await expectRequest(url())).flush({ ...page, data: [{ ...first, positions: [{ ...first.positions[0], department }] }] });
    expect(await screen.findByText('БУХ')).toHaveAttribute('title', 'Бухгалтерія');
    expect(screen.queryByText('Бухгалтерія')).not.toBeInTheDocument();
  });

  it('disables actions without their permissions', async () => {
    const user = await renderEmployees(['employment:read', 'employment:create']);
    (await expectRequest(url())).flush(page);
    expect(await screen.findByRole('cell', { name: 'Петренко Іван' })).toBeInTheDocument();
    // Hiring also needs person:read, to choose the person.
    expect(screen.getByRole('button', { name: 'Прийняти на роботу' })).toBeDisabled();
    await user.click(screen.getByRole('button', { name: 'Дії: Петренко Іван' }));
    for (const name of ['Редагувати', 'Видалити']) {
      expect(await screen.findByRole('menuitem', { name })).toBeDisabled();
    }
  });

  it('opens the profile', async () => {
    const user = await renderEmployees(['employment:read']);
    (await expectRequest(url())).flush(page);
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigateByUrl').mockResolvedValue(true);
    await choose(user, 'Петренко Іван', 'Профіль працівника');
    expect(String(navigate.mock.calls[0]?.[0])).toBe('/hr/employees/10');
  });

  it('filters, searches and sorts from the first page', async () => {
    const user = await renderEmployees();
    (await expectRequest(url())).flush(page);
    await user.click(await screen.findByRole('button', { name: 'Наступна сторінка' }));
    (await expectRequest(url({ page: 2 }))).flush(page);

    await user.click(screen.getByRole('combobox', { name: 'Стан' }));
    await user.click(await screen.findByRole('option', { name: 'Завершені' }));
    (await expectRequest(url({ status: 'ended' }))).flush(page);

    await user.click(within(screen.getByRole('columnheader', { name: /Посада/ })).getByRole('button'));
    const sorted = url({ status: 'ended', sort: 'position' });
    (await expectRequest(sorted)).flush(page);

    await user.type(screen.getByRole('searchbox', { name: 'Пошук' }), 'iv ');
    (await expectRequest(`${sorted}&search=iv`)).flush({ ...page, data: [], total: 0 });
    expect(await screen.findByText('Нікого не знайдено')).toBeInTheDocument();
  });

  it('goes back when the page it is on becomes empty', async () => {
    const user = await renderEmployees();
    (await expectRequest(url())).flush(page);
    await user.click(await screen.findByRole('button', { name: 'Наступна сторінка' }));
    (await expectRequest(url({ page: 2 }))).flush({ ...page, data: [], total: 20 });
    await expectRequest(url());
  });

  it('shows an error when the list fails to load', async () => {
    await renderEmployees();
    (await expectRequest(url())).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити список');
  });

  it('opens the hire, edit and delete dialogs', async () => {
    const user = await renderEmployees();
    (await expectRequest(url())).flush(page);
    await user.click(screen.getByRole('button', { name: 'Прийняти на роботу' }));
    expect(await screen.findByRole('heading', { name: 'Прийняти на роботу' })).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Скасувати' }));
    for (const [action, heading] of [
      ['Редагувати', 'Редагувати працевлаштування'],
      ['Видалити', 'Видалити працевлаштування'],
    ]) {
      await choose(user, 'Петренко Іван', action);
      expect(await screen.findByRole('heading', { name: heading })).toBeInTheDocument();
      await user.click(screen.getByRole('button', { name: 'Скасувати' }));
    }
  });
});
