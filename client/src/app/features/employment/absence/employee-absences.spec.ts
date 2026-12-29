import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { fireEvent, render, screen, waitFor, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { formatDate } from '@/shared/format-date';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { EmployeeAbsences } from './employee-absences';
import type { AbsenceOverview } from './absence.types';

const URL = '/api/v1/employments/10/absences';
const overview: AbsenceOverview = {
  balances: [
    { id: 2, start_date: '2025-01-01', end_date: '2025-12-31', days: 14 },
    { id: 1, start_date: '2024-01-01', end_date: '2024-12-31', days: 7 },
  ],
  absences: [
    { id: 4, type: 'vacation', start_date: '2026-08-01', end_date: '2026-08-14', days: 14 },
    { id: 3, type: 'sick', start_date: '2026-02-03', end_date: '2026-02-03', days: 1 },
  ],
};
const ALL = ['absence:read', 'absence:create', 'absence:update', 'absence:delete'];

async function renderPage(permissions = ALL) {
  signIn({ id: 1, login: 'admin' });
  await render(EmployeeAbsences, {
    providers: [provideHttpClient(), provideHttpClientTesting()],
    inputs: { employmentId: 10 },
    configureTestBed: withPermissions(permissions),
  });
  return userEvent.setup();
}

function setDate(label: string, value: string) {
  fireEvent.input(screen.getByLabelText(label), { target: { value: formatDate(value) } });
}

describe('EmployeeAbsences', () => {
  it('shows the balances with their total and the days off', async () => {
    await renderPage(['absence:read']);
    (await expectRequest(URL)).flush(overview);

    const balances = within(await screen.findByRole('region', { name: 'Залишки відпусток' }));
    expect(balances.getByRole('cell', { name: '01.01.2025 – 31.12.2025' })).toBeInTheDocument();
    expect(balances.getByText('21 день')).toBeInTheDocument();
    const absences = within(screen.getByRole('region', { name: 'Відсутності' }));
    const sick = within(absences.getByRole('cell', { name: 'Лікарняний' }).closest('tr')!);
    expect(sick.getByRole('cell', { name: '03.02.2026' })).toBeInTheDocument();

    for (const name of ['Додати залишок', 'Додати відсутність', 'Редагувати залишок 01.01.2025 – 31.12.2025', 'Видалити Лікарняний 03.02.2026']) {
      expect(screen.getByRole('button', { name })).toBeDisabled();
    }
  });

  it('says when nothing is recorded', async () => {
    await renderPage();
    (await expectRequest(URL)).flush({ ...overview, balances: [], absences: [] });
    expect(await screen.findByText('Залишків ще не записано')).toBeInTheDocument();
    expect(screen.getByText('Відсутностей ще не записано')).toBeInTheDocument();
    expect(screen.queryByText(/Усього не використано/)).not.toBeInTheDocument();
  });

  it('reports a failed load', async () => {
    await renderPage();
    (await expectRequest(URL)).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити відпустки та відсутності');
  });

  it('adds days off, counting them from the dates until the user corrects the number', async () => {
    const user = await renderPage();
    (await expectRequest(URL)).flush(overview);
    await user.click(await screen.findByRole('button', { name: 'Додати відсутність' }));
    const dialog = await screen.findByRole('dialog');
    const days = within(dialog).getByRole('spinbutton', { name: 'Днів' });

    setDate('Перший день', '2026-08-20');
    expect(days).toHaveValue(null);
    setDate('Останній день', '2026-08-24');
    expect(days).toHaveValue(5);
    setDate('Останній день', '2026-08-31');
    expect(days).toHaveValue(12);
    await user.clear(days);
    await user.type(days, '11');
    setDate('Перший день', '2026-08-19');
    expect(days).toHaveValue(11);

    await user.click(within(dialog).getByRole('combobox', { name: 'Вид' }));
    await user.click(await screen.findByRole('option', { name: 'Без збереження зарплати' }));
    await user.click(within(dialog).getByRole('button', { name: 'Додати' }));
    const req = await expectRequest({ method: 'POST', url: '/api/v1/employments/10/absences' });
    expect(req.request.body).toEqual({ type: 'unpaid', start_date: '2026-08-19', end_date: '2026-08-31', days: 11 });
    req.flush(...errorResponse(409, 'На ці дні вже записано іншу відсутність'));
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('На ці дні вже записано іншу відсутність');

    await user.click(within(dialog).getByRole('button', { name: 'Додати' }));
    (await expectRequest({ method: 'POST', url: '/api/v1/employments/10/absences' })).flush({});
    await expectRequest(URL);
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    // The old data stays while the new one loads.
    expect(screen.getByRole('cell', { name: 'Лікарняний' })).toBeInTheDocument();
  });

  it('keeps a corrected number of days when editing', async () => {
    const user = await renderPage();
    (await expectRequest(URL)).flush({ ...overview, absences: [{ ...overview.absences[0], days: 13 }] });
    await user.click(await screen.findByRole('button', { name: 'Редагувати Відпустка 01.08.2026 – 14.08.2026' }));
    await screen.findByRole('dialog');
    setDate('Останній день', '2026-08-15');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/absences/4' });
    expect(req.request.body).toEqual({ type: 'vacation', start_date: '2026-08-01', end_date: '2026-08-15', days: 13 });
  });

  it('adds and edits a balance', async () => {
    const user = await renderPage();
    (await expectRequest(URL)).flush(overview);
    await user.click(await screen.findByRole('button', { name: 'Додати залишок' }));
    await screen.findByRole('dialog');
    setDate('Початок періоду', '2023-01-01');
    setDate('Кінець періоду', '2023-12-31');
    const days = screen.getByRole('spinbutton', { name: 'Невикористано днів' });
    await user.type(days, '2.5');
    await user.click(screen.getByRole('button', { name: 'Додати' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Кількість днів має бути цілим числом');
    await user.clear(days);
    await user.type(days, '3');
    await user.click(screen.getByRole('button', { name: 'Додати' }));
    const created = await expectRequest({ method: 'POST', url: '/api/v1/employments/10/vacation-balances' });
    expect(created.request.body).toEqual({ start_date: '2023-01-01', end_date: '2023-12-31', days: 3 });
    created.flush({});
    (await expectRequest(URL)).flush(overview);
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());

    await user.click(screen.getByRole('button', { name: 'Редагувати залишок 01.01.2024 – 31.12.2024' }));
    expect(await screen.findByRole('spinbutton', { name: 'Невикористано днів' })).toHaveValue(7);
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    await expectRequest({ method: 'PATCH', url: '/api/v1/vacation-balances/1' });
  });

  it('fills the period of a balance with the chosen year', async () => {
    const user = await renderPage();
    (await expectRequest(URL)).flush(overview);
    await user.click(await screen.findByRole('button', { name: 'Додати залишок' }));
    await screen.findByRole('dialog');
    // Replaces what was entered before, even if it is not a date.
    fireEvent.input(screen.getByLabelText('Початок періоду'), { target: { value: 'abc' } });

    const year = new Date().getFullYear() - 1;
    await user.click(screen.getByRole('button', { name: 'Обрати рік' }));
    await user.click(await screen.findByRole('menuitem', { name: String(year) }));
    expect(screen.getByLabelText('Початок періоду')).toHaveValue(`01.01.${year}`);
    expect(screen.getByLabelText('Кінець періоду')).toHaveValue(`31.12.${year}`);

    await user.type(screen.getByRole('spinbutton', { name: 'Невикористано днів' }), '5');
    await user.click(screen.getByRole('button', { name: 'Додати' }));
    const req = await expectRequest({ method: 'POST', url: '/api/v1/employments/10/vacation-balances' });
    expect(req.request.body).toEqual({ start_date: `${year}-01-01`, end_date: `${year}-12-31`, days: 5 });
  });

  it.each([
    ['Видалити Лікарняний 03.02.2026', 'Лікарняний, 03.02.2026', '/api/v1/absences/3'],
    ['Видалити залишок 01.01.2024 – 31.12.2024', '01.01.2024 – 31.12.2024, 7 днів', '/api/v1/vacation-balances/1'],
  ])('%s after confirmation', async (button, what, url) => {
    const user = await renderPage();
    (await expectRequest(URL)).flush(overview);
    await user.click(await screen.findByRole('button', { name: button }));
    const dialog = await screen.findByRole('dialog');
    expect(dialog).toHaveTextContent(`Запис ${what} буде видалено назавжди.`);
    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url })).flush(...errorResponse(500));
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Не вдалося видалити запис');
    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url })).flush(null);
    await expectRequest(URL);
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });
});
