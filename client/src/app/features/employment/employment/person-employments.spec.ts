import { provideHttpClient } from '@angular/common/http';
import { type TestRequest, provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { render, screen, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import type { Employment } from './employment.types';
import { PersonEmployments } from './person-employments';

const URL = '/api/v1/people/5/employments';
const person = { id: 5, surname: 'Петренко', name: 'Іван', patronymic: null };
const history: Employment[] = [
  { id: 11, person, positions: [{ position: { id: 4, name: 'Юрист', status: 'active' }, department: { id: 6, name: 'Канцелярія', short_name: 'КАНЦ', status: 'active' }, fte: 100, start_date: '2025-01-01', end_date: null, status: 'current' }], start_date: '2025-01-01', end_date: null, status: 'current' },
  { id: 10, person, positions: [{ position: { id: 3, name: 'Бухгалтер', status: 'active' }, department: null, fte: 50, start_date: null, end_date: '2020-12-31', status: 'ended' }], start_date: null, end_date: '2020-12-31', status: 'ended' },
];

async function renderPage(
  permissions = ['employment:read', 'employment:create', 'employment:update', 'employment:delete'],
  personResponse: Readonly<Parameters<TestRequest['flush']>> = [person],
) {
  signIn({ id: 1, login: 'admin' });
  await render(PersonEmployments, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    inputs: { id: '5' },
    configureTestBed: withPermissions(permissions),
  });
  (await expectRequest('/api/v1/people/5')).flush(...personResponse);
  return userEvent.setup();
}

async function choose(user: ReturnType<typeof userEvent.setup>, name: string, action: string) {
  await user.click(await screen.findByRole('button', { name: `Дії: ${name}` }));
  await user.click(await screen.findByRole('menuitem', { name: action }));
}

describe('PersonEmployments', () => {
  it('shows the history and disables what the user may not do', async () => {
    const user = await renderPage(['employment:read']);
    (await expectRequest(URL)).flush(history);

    const ended = within((await screen.findByRole('cell', { name: 'Бухгалтер, 50% до 31.12.2020' })).closest('tr')!);
    for (const name of ['—', '31.12.2020', 'Завершено']) {
      expect(ended.getByRole('cell', { name })).toBeInTheDocument();
    }
    expect(screen.getByRole('cell', { name: 'Працює' })).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Прийняти на роботу' })).toBeDisabled();
    await user.click(screen.getByRole('button', { name: 'Дії: Юрист — Канцелярія' }));
    for (const name of ['Редагувати', 'Видалити']) {
      expect(await screen.findByRole('menuitem', { name })).toBeDisabled();
    }
    expect(screen.getByRole('menuitem', { name: 'Профіль працівника' })).toBeEnabled();
  });

  it('links back to the person and the list', async () => {
    await renderPage();
    expect(await screen.findByRole('heading', { name: 'Працевлаштування' })).toBeInTheDocument();
    const breadcrumbs = within(screen.getByRole('navigation', { name: 'Навігаційний ланцюжок' }));
    expect(breadcrumbs.getByRole('link', { name: 'Люди' })).toHaveAttribute('href', '/people');
    expect(breadcrumbs.getByRole('link', { name: 'Петренко Іван' })).toHaveAttribute('href', '/people/5');
  });

  it.each([
    [404, 'Людину не знайдено'],
    [500, 'Не вдалося завантажити дані'],
  ])('reports a person that failed to load (%i)', async (status, message) => {
    await renderPage(undefined, errorResponse(status));
    expect(await screen.findByRole('alert')).toHaveTextContent(message);
    expect(screen.queryByRole('button', { name: 'Прийняти на роботу' })).not.toBeInTheDocument();
  });

  it('says when there is no history', async () => {
    await renderPage();
    (await expectRequest(URL)).flush([]);
    expect(await screen.findByText('Працевлаштувань ще немає')).toBeInTheDocument();
  });

  it('reports a failed load', async () => {
    await renderPage();
    (await expectRequest(URL)).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити працевлаштування');
  });

  it('hires this person and edits an employment', async () => {
    const user = await renderPage();
    (await expectRequest(URL)).flush(history);
    await user.click(await screen.findByRole('button', { name: 'Прийняти на роботу' }));
    expect(await screen.findByRole('dialog')).toHaveTextContent('Петренко Іван');
    await user.click(screen.getByRole('button', { name: 'Скасувати' }));

    await choose(user, 'Бухгалтер', 'Редагувати');
    expect(await screen.findByLabelText('Останній день 1')).toHaveValue('31.12.2020');
  });

  it('deletes after confirmation and reloads', async () => {
    const user = await renderPage();
    (await expectRequest(URL)).flush(history);
    await choose(user, 'Юрист — Канцелярія', 'Видалити');
    const dialog = await screen.findByRole('dialog');
    expect(dialog).toHaveTextContent('Петренко Іван (Юрист — Канцелярія)');

    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest('/api/v1/employments/11')).flush(...errorResponse(500));
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Не вдалося видалити працевлаштування');

    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url: '/api/v1/employments/11' })).flush(null);
    await expectRequest({ method: 'GET', url: URL });
  });
});
