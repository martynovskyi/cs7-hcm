import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { render, screen, waitFor, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { Departments } from './departments';

const URL = '/api/v1/departments';
const departments = [
  { id: 3, name: 'Бухгалтерія', short_name: null, status: 'active' },
  { id: 4, name: 'Канцелярія', short_name: 'КАНЦ', status: 'active' },
  { id: 5, name: 'Архів', short_name: null, status: 'inactive' },
];

async function renderDepartments(
  permissions = ['department:read', 'department:create', 'department:update', 'department:delete'],
) {
  signIn({ id: 1, login: 'admin' });
  await render(Departments, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    configureTestBed: withPermissions(permissions),
  });
  return userEvent.setup();
}

async function choose(user: ReturnType<typeof userEvent.setup>, name: string, action: string) {
  await user.click(await screen.findByRole('button', { name: `Дії: ${name}` }));
  await user.click(await screen.findByRole('menuitem', { name: action }));
}

describe('Departments', () => {
  it('lists departments and disables what the user may not do', async () => {
    await renderDepartments(['department:read']);
    (await expectRequest(URL)).flush(departments);
    expect(await screen.findByText('Канцелярія')).toBeInTheDocument();
    expect(screen.getByText('КАНЦ')).toBeInTheDocument();
    for (const name of ['Імпорт', 'Створити', 'Дії: Канцелярія']) {
      expect(screen.getByRole('button', { name })).toBeDisabled();
    }
  });

  it('offers the import to those who may create', async () => {
    await renderDepartments(['department:read', 'department:create']);
    expect(screen.getByRole('button', { name: 'Імпорт' })).toBeEnabled();
  });

  it('says when there are none', async () => {
    await renderDepartments();
    (await expectRequest(URL)).flush([]);
    expect(await screen.findByText('Ще немає жодного підрозділу')).toBeInTheDocument();
  });

  it('reports a failed load', async () => {
    await renderDepartments();
    (await expectRequest(URL)).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити список');
  });

  it('creates a department, showing the server error first, and reloads', async () => {
    const user = await renderDepartments();
    (await expectRequest(URL)).flush(departments);
    await user.click(screen.getByRole('button', { name: 'Створити' }));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByRole('heading', { name: 'Новий підрозділ' })).toBeInTheDocument();
    await user.type(within(dialog).getByRole('textbox', { name: 'Назва' }), 'Канцелярія');

    await user.click(within(dialog).getByRole('button', { name: 'Створити' }));
    const req = await expectRequest({ method: 'POST', url: URL });
    expect(req.request.body).toEqual({ name: 'Канцелярія', short_name: null });
    req.flush(...errorResponse(409, 'Підрозділ з такою назвою вже існує'));
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Підрозділ з такою назвою вже існує');

    await user.click(within(dialog).getByRole('button', { name: 'Створити' }));
    (await expectRequest({ method: 'POST', url: URL })).flush({});
    await expectRequest({ method: 'GET', url: URL });
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });

  it('renames a department', async () => {
    const user = await renderDepartments();
    (await expectRequest(URL)).flush(departments);
    await user.click(await screen.findByRole('button', { name: 'Редагувати Канцелярія' }));
    const name = await screen.findByRole('textbox', { name: 'Назва' });
    expect(name).toHaveValue('Канцелярія');
    await user.type(name, ' 2');
    const shortName = screen.getByRole('textbox', { name: 'Скорочення' });
    expect(shortName).toHaveValue('КАНЦ');
    await user.type(shortName, '2');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    const req = await expectRequest({ method: 'PATCH', url: `${URL}/4` });
    expect(req.request.body).toEqual({ name: 'Канцелярія 2', short_name: 'КАНЦ2' });
  });

  it('shows active departments first and filters by status', async () => {
    const user = await renderDepartments();
    (await expectRequest(URL)).flush(departments);
    expect(await screen.findByText('Канцелярія')).toBeInTheDocument();
    expect(screen.queryByText('Архів')).not.toBeInTheDocument();

    await user.click(screen.getByRole('radio', { name: 'Неактивні: 1' }));
    expect(await screen.findByText('Архів')).toBeInTheDocument();
    expect(screen.queryByText('Канцелярія')).not.toBeInTheDocument();
  });

  it('says when none has the chosen status', async () => {
    await renderDepartments();
    (await expectRequest(URL)).flush([departments[2]]);
    expect(await screen.findByText('Немає підрозділів з таким станом')).toBeInTheDocument();
  });

  it('makes a department inactive and active again, or explains why it cannot', async () => {
    const user = await renderDepartments();
    (await expectRequest(URL)).flush(departments);
    await choose(user, 'Канцелярія', 'Зробити неактивним');
    const failed = await expectRequest({ method: 'PATCH', url: `${URL}/4/status` });
    expect(failed.request.body).toEqual({ status: 'inactive' });
    failed.flush(...errorResponse(404, 'Підрозділ не знайдено'));
    expect(await screen.findByRole('alert')).toHaveTextContent('Підрозділ не знайдено');

    await choose(user, 'Канцелярія', 'Зробити неактивним');
    (await expectRequest({ method: 'PATCH', url: `${URL}/4/status` })).flush({});
    (await expectRequest({ method: 'GET', url: URL })).flush([departments[0], departments[2]]);
    await waitFor(() => expect(screen.queryByText('Канцелярія')).not.toBeInTheDocument());
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();

    await user.click(screen.getByRole('radio', { name: 'Усі: 2' }));
    await choose(user, 'Архів', 'Зробити активним');
    const req = await expectRequest({ method: 'PATCH', url: `${URL}/5/status` });
    expect(req.request.body).toEqual({ status: 'active' });
  });

  it('keeps the name on one line: Enter saves and pasted line breaks become spaces', async () => {
    const user = await renderDepartments();
    await user.click(screen.getByRole('button', { name: 'Створити' }));
    await user.click(await screen.findByRole('textbox', { name: 'Назва' }));
    await user.paste('Кафедра менеджменту \nта логістики');
    await user.keyboard('{Enter}');
    const req = await expectRequest({ method: 'POST', url: URL });
    expect(req.request.body).toEqual({ name: 'Кафедра менеджменту та логістики', short_name: null });
  });

  it('deletes after confirmation, or explains why it cannot', async () => {
    const user = await renderDepartments();
    (await expectRequest(URL)).flush(departments);
    await choose(user, 'Канцелярія', 'Видалити');
    const dialog = await screen.findByRole('dialog');
    expect(dialog).toHaveTextContent('Підрозділ Канцелярія буде видалено назавжди.');

    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest(`${URL}/4`)).flush(...errorResponse(409, 'Підрозділ вказано у працевлаштуваннях'));
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Підрозділ вказано у працевлаштуваннях');

    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url: `${URL}/4` })).flush(null);
    (await expectRequest({ method: 'GET', url: URL })).flush([departments[0]]);
    await waitFor(() => expect(screen.queryByText('Канцелярія')).not.toBeInTheDocument());
  });
});
