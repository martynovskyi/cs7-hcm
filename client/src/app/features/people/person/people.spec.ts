import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { MatPaginatorIntl } from '@angular/material/paginator';
import { Router, provideRouter } from '@angular/router';
import { render, screen, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { UkPaginatorIntl } from '@/shared/uk-paginator-intl';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { People } from './people';
import type { PeoplePage } from './person.types';

const BY_NAME = '&sort=full_name&order=asc';
const FIRST_PAGE = `/api/v1/people?page=1&limit=20${BY_NAME}`;
const page: PeoplePage = {
  data: [
    { id: 1, surname: 'Петренко', name: 'Іван', patronymic: 'Олексійович', birth_date: '1990-05-01' },
    { id: 2, surname: 'Шевчук', name: 'Олена', patronymic: null, birth_date: null },
  ],
  total: 45,
  page: 1,
  limit: 20,
};
const empty: PeoplePage = { ...page, data: [], total: 0 };

async function renderPeople(permissions = ['person:read', 'person:create', 'person:update']) {
  signIn({ id: 1, login: 'admin' });
  await render(People, {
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

describe('People', () => {
  it('lists the first page of people', async () => {
    await renderPeople();
    (await expectRequest(FIRST_PAGE)).flush(page);

    const link = await screen.findByRole('link', { name: 'Петренко Іван Олексійович' });
    expect(link).toHaveAttribute('href', '/people/1');
    expect(within(link.closest('tr')!).getByText('01.05.1990')).toBeInTheDocument();
    const second = screen.getByRole('link', { name: 'Шевчук Олена' }).closest('tr')!;
    expect(within(second).getByText('—')).toBeInTheDocument();
    expect(screen.getByText('1–20 з 45')).toBeInTheDocument();
  });

  it('opens a person on row click', async () => {
    const { navigate, user } = await renderPeople();
    (await expectRequest(FIRST_PAGE)).flush(page);
    await user.click(await screen.findByRole('cell', { name: '01.05.1990' }));
    expect(navigate).toHaveBeenCalledWith(['/people', 1]);
  });

  it('searches after typing stops and resets to the first page', async () => {
    const { user } = await renderPeople();
    (await expectRequest(FIRST_PAGE)).flush(page);
    await user.click(await screen.findByRole('button', { name: 'Наступна сторінка' }));
    (await expectRequest(`/api/v1/people?page=2&limit=20${BY_NAME}`)).flush({ ...page, page: 2 });

    await user.type(screen.getByRole('searchbox', { name: 'Пошук' }), 'iv ');

    (await expectRequest(`${FIRST_PAGE}&search=iv`)).flush(empty);
    expect(await screen.findByText('Нікого не знайдено')).toBeInTheDocument();
    TestBed.inject(HttpTestingController).expectNone((req) => req.urlWithParams.endsWith('search=i'));
  });

  it('sorts by a column, reverses it on the second click and returns to the first page', async () => {
    const { user } = await renderPeople();
    (await expectRequest(FIRST_PAGE)).flush(page);
    expect(await screen.findByRole('columnheader', { name: /Прізвище/ })).toHaveAttribute('aria-sort', 'ascending');
    await user.click(await screen.findByRole('button', { name: 'Наступна сторінка' }));
    (await expectRequest(`/api/v1/people?page=2&limit=20${BY_NAME}`)).flush({ ...page, page: 2 });

    const header = screen.getByRole('columnheader', { name: /Дата народження/ });
    await user.click(within(header).getByRole('button'));
    (await expectRequest('/api/v1/people?page=1&limit=20&sort=birth_date&order=asc')).flush(page);
    await user.click(within(header).getByRole('button'));
    (await expectRequest('/api/v1/people?page=1&limit=20&sort=birth_date&order=desc')).flush(page);
    expect(header).toHaveAttribute('aria-sort', 'descending');
  });

  it('changes the page size', async () => {
    const { user } = await renderPeople();
    (await expectRequest(FIRST_PAGE)).flush(page);
    await user.click(await screen.findByRole('combobox'));
    await user.click(await screen.findByRole('option', { name: '50' }));
    await expectRequest(`/api/v1/people?page=1&limit=50${BY_NAME}`);
  });

  it('says when there is nobody yet', async () => {
    await renderPeople();
    (await expectRequest(FIRST_PAGE)).flush(empty);
    expect(await screen.findByText('Ще нікого не додано')).toBeInTheDocument();
  });

  it('shows an error when the list fails to load', async () => {
    await renderPeople();
    (await expectRequest(FIRST_PAGE)).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити список');
    expect(screen.queryByText('Ще нікого не додано')).not.toBeInTheDocument();
  });

  it('disables create and edit without their permissions', async () => {
    await renderPeople(['person:read']);
    (await expectRequest(FIRST_PAGE)).flush(page);
    expect(screen.getByRole('button', { name: 'Створити' })).toBeDisabled();
    expect(await screen.findByRole('button', { name: 'Редагувати Шевчук Олена' })).toBeDisabled();
  });

  it('edits from the list without opening the row, then reloads', async () => {
    const { navigate, user } = await renderPeople();
    (await expectRequest(FIRST_PAGE)).flush(page);
    await user.click(await screen.findByRole('button', { name: 'Редагувати Шевчук Олена' }));
    expect(await screen.findByRole('textbox', { name: 'Прізвище' })).toHaveValue('Шевчук');
    expect(navigate).not.toHaveBeenCalled();

    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    (await expectRequest({ method: 'PATCH', url: '/api/v1/people/2' })).flush({});
    await expectRequest(FIRST_PAGE);
  });

  it('offers the import only to those who may both create and update', async () => {
    await renderPeople();
    expect(screen.getByRole('button', { name: 'Імпорт' })).toBeEnabled();
  });

  it('disables the import without person:update', async () => {
    await renderPeople(['person:read', 'person:create']);
    expect(screen.getByRole('button', { name: 'Імпорт' })).toBeDisabled();
  });

  it('opens the create dialog', async () => {
    const { user } = await renderPeople();
    await user.click(screen.getByRole('button', { name: 'Створити' }));
    expect(await screen.findByRole('heading', { name: 'Нова людина' })).toBeInTheDocument();
  });
});
