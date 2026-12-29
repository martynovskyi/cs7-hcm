import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { render, screen, waitFor, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { EmployeeProfile } from './employee-profile';
import type { Employment } from './employment.types';

const URL = '/api/v1/employments/10';
const HISTORY = '/api/v1/people/5/employments';
const person = { id: 5, surname: 'Петренко', name: 'Іван', patronymic: null };
const employment: Employment = {
  id: 10,
  person,
  positions: [
    {
      position: { id: 4, name: 'Юрист', status: 'active' },
      department: { id: 6, name: 'Канцелярія', short_name: 'КАНЦ', status: 'active' },
      fte: 50,
      start_date: '2024-07-01',
      end_date: null,
      status: 'current',
    },
    {
      position: { id: 3, name: 'Бухгалтер', status: 'active' },
      department: null,
      fte: 100,
      start_date: '2024-01-15',
      end_date: '2024-06-30',
      status: 'ended',
    },
  ],
  start_date: '2024-01-15',
  end_date: null,
  status: 'current',
};
const former: Employment = {
  ...employment,
  id: 9,
  positions: [{ position: { id: 3, name: 'Бухгалтер', status: 'active' }, department: null, fte: 100, start_date: null, end_date: '2020-12-31', status: 'ended' }],
  start_date: null,
  end_date: '2020-12-31',
  status: 'ended',
};
const ALL = ['employment:read', 'employment:update', 'employment:delete', 'person:read', 'absence:read'];

async function renderPage(permissions = ALL) {
  signIn({ id: 1, login: 'admin' });
  await render(EmployeeProfile, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    inputs: { id: '10' },
    configureTestBed: withPermissions(permissions),
  });
  return userEvent.setup();
}

async function section(name: string) {
  return within(await screen.findByRole('region', { name }));
}

describe('EmployeeProfile', () => {
  it('shows the name, the job, the days off and the other employments', async () => {
    await renderPage();
    (await expectRequest(URL)).flush(employment);
    (await expectRequest(HISTORY)).flush([employment, former]);
    (await expectRequest(`${URL}/absences`)).flush({ balances: [], absences: [] });

    expect(await screen.findByRole('heading', { level: 1, name: 'Петренко Іван' })).toBeInTheDocument();
    // The person is changed on their own page.
    expect(screen.getByRole('link', { name: 'Відкрити в «Люди»' })).toHaveAttribute('href', '/people/5');

    const job = await section('Робота');
    for (const name of ['Посада, ставка Юрист, 50% Канцелярія з 01.07.2024 Бухгалтер, 100% 15.01.2024 – 30.06.2024', 'Дата прийняття 15.01.2024', 'Дата звільнення —', 'Стан Працює']) {
      expect(job.getByRole('row', { name })).toBeInTheDocument();
    }
    expect(await screen.findByRole('region', { name: 'Залишки відпусток' })).toBeInTheDocument();
    expect(screen.getByRole('region', { name: 'Відсутності' })).toBeInTheDocument();

    const others = await section('Інші працевлаштування');
    expect(others.getAllByRole('link')).toHaveLength(1);
    expect(others.getByRole('link', { name: 'Бухгалтер' })).toHaveAttribute('href', '/hr/employees/9');
    expect(others.getByRole('cell', { name: '31.12.2020' })).toBeInTheDocument();
  });

  it('shows only what the user has access to', async () => {
    await renderPage(['employment:read']);
    (await expectRequest(URL)).flush(employment);
    (await expectRequest(HISTORY)).flush([employment]);

    expect(await screen.findByRole('heading', { level: 1, name: 'Петренко Іван' })).toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Відкрити в «Люди»' })).not.toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Редагувати' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Видалити' })).toBeDisabled();
    expect(screen.queryByRole('region', { name: 'Відсутності' })).not.toBeInTheDocument();
    expect(screen.queryByRole('region', { name: 'Інші працевлаштування' })).not.toBeInTheDocument();
    TestBed.inject(HttpTestingController).verify();
  });

  it.each([
    [404, 'Працевлаштування не знайдено'],
    [500, 'Не вдалося завантажити дані'],
  ])('reports a failed load (%i)', async (status, message) => {
    await renderPage();
    (await expectRequest(URL)).flush(...errorResponse(status));
    expect(await screen.findByRole('alert')).toHaveTextContent(message);
  });

  it('still shows the job when the rest fails to load', async () => {
    await renderPage(['employment:read']);
    (await expectRequest(URL)).flush(employment);
    (await expectRequest(HISTORY)).flush(...errorResponse(500));
    expect(await screen.findByText('Не вдалося завантажити інші працевлаштування')).toBeInTheDocument();
    expect(screen.getByRole('row', { name: 'Стан Працює' })).toBeInTheDocument();
  });

  it('shows the new data after editing', async () => {
    const user = await renderPage(['employment:read', 'employment:update']);
    (await expectRequest(URL)).flush(employment);
    (await expectRequest(HISTORY)).flush([employment]);
    await user.click(await screen.findByRole('button', { name: 'Редагувати' }));
    const dialog = await screen.findByRole('dialog');
    (await expectRequest((req) => req.url === '/api/v1/positions')).flush([employment.positions[0].position]);
    (await expectRequest((req) => req.url === '/api/v1/departments')).flush([employment.positions[0].department]);
    await user.click(within(dialog).getByRole('button', { name: 'Зберегти' }));
    (await expectRequest({ method: 'PATCH', url: URL })).flush(employment);
    (await expectRequest({ method: 'GET', url: URL })).flush({ ...employment, end_date: '2026-06-30', status: 'ended' });
    expect(await screen.findByRole('row', { name: 'Дата звільнення 30.06.2026' })).toBeInTheDocument();
  });

  it('goes to the list after deleting', async () => {
    const user = await renderPage(['employment:read', 'employment:delete']);
    (await expectRequest(URL)).flush(employment);
    (await expectRequest(HISTORY)).flush([employment]);
    const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
    await user.click(await screen.findByRole('button', { name: 'Видалити' }));
    await user.click(within(await screen.findByRole('dialog')).getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url: URL })).flush(null);
    await waitFor(() => expect(navigate).toHaveBeenCalledWith(['/hr/employees']));
  });
});
