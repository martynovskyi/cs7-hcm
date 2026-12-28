import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { provideRouter } from '@angular/router';
import { render, screen, waitFor, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { Positions } from './positions';

const URL = '/api/v1/positions';
const positions = [
  { id: 3, name: 'Бухгалтер' },
  { id: 4, name: 'Юрист' },
];

async function renderPositions(
  permissions = ['position:read', 'position:create', 'position:update', 'position:delete'],
) {
  signIn({ id: 1, login: 'admin' });
  await render(Positions, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    configureTestBed: withPermissions(permissions),
  });
  return userEvent.setup();
}

describe('Positions', () => {
  it('lists positions and disables what the user may not do', async () => {
    await renderPositions(['position:read']);
    (await expectRequest(URL)).flush(positions);
    expect(await screen.findByRole('cell', { name: 'Юрист' })).toBeInTheDocument();
    for (const name of ['Імпорт', 'Створити', 'Редагувати Юрист', 'Видалити Юрист']) {
      expect(screen.getByRole('button', { name })).toBeDisabled();
    }
  });

  it('offers the import to those who may create', async () => {
    await renderPositions(['position:read', 'position:create']);
    expect(screen.getByRole('button', { name: 'Імпорт' })).toBeEnabled();
  });

  it('says when there are none', async () => {
    await renderPositions();
    (await expectRequest(URL)).flush([]);
    expect(await screen.findByText('Ще немає жодної посади')).toBeInTheDocument();
  });

  it('reports a failed load', async () => {
    await renderPositions();
    (await expectRequest(URL)).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити список');
  });

  it('creates a position, showing the server error first, and reloads', async () => {
    const user = await renderPositions();
    (await expectRequest(URL)).flush(positions);
    await user.click(screen.getByRole('button', { name: 'Створити' }));
    const dialog = await screen.findByRole('dialog');
    expect(within(dialog).getByRole('heading', { name: 'Нова посада' })).toBeInTheDocument();
    await user.type(within(dialog).getByRole('textbox', { name: 'Назва' }), 'Юрист');

    await user.click(within(dialog).getByRole('button', { name: 'Створити' }));
    const req = await expectRequest({ method: 'POST', url: URL });
    expect(req.request.body).toEqual({ name: 'Юрист' });
    req.flush(...errorResponse(409, 'Посада з такою назвою вже існує'));
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Посада з такою назвою вже існує');

    await user.click(within(dialog).getByRole('button', { name: 'Створити' }));
    (await expectRequest({ method: 'POST', url: URL })).flush({});
    await expectRequest({ method: 'GET', url: URL });
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });

  it('renames a position', async () => {
    const user = await renderPositions();
    (await expectRequest(URL)).flush(positions);
    await user.click(await screen.findByRole('button', { name: 'Редагувати Юрист' }));
    const name = await screen.findByRole('textbox', { name: 'Назва' });
    expect(name).toHaveValue('Юрист');
    await user.type(name, 'консульт');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    const req = await expectRequest({ method: 'PATCH', url: `${URL}/4` });
    expect(req.request.body).toEqual({ name: 'Юристконсульт' });
  });

  it('deletes after confirmation, or explains why it cannot', async () => {
    const user = await renderPositions();
    (await expectRequest(URL)).flush(positions);
    await user.click(await screen.findByRole('button', { name: 'Видалити Юрист' }));
    const dialog = await screen.findByRole('dialog');
    expect(dialog).toHaveTextContent('Посаду Юрист буде видалено назавжди.');

    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest(`${URL}/4`)).flush(...errorResponse(409, 'Посаду вказано у працевлаштуваннях'));
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Посаду вказано у працевлаштуваннях');

    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url: `${URL}/4` })).flush(null);
    (await expectRequest({ method: 'GET', url: URL })).flush([positions[0]]);
    await waitFor(() => expect(screen.queryByRole('cell', { name: 'Юрист' })).not.toBeInTheDocument());
  });
});
