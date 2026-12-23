import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { render, screen, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { PersonImport } from './person-import';
import type { ImportPreview, ImportRow } from './person-import.types';

const PREVIEW = '/api/v1/people/import/preview';
const base: ImportRow = {
  line: 2, status: 'new', surname: 'Шевчук', name: 'Олена', patronymic: null, birth_date: '1995-03-04',
  error: null, matches: [], duplicate_of: null,
};
const preview: ImportPreview = {
  rows: [
    base,
    {
      ...base, line: 3, status: 'conflict', surname: 'Петренко', name: 'Іван', birth_date: null,
      matches: [{ id: 5, surname: 'Петренко', name: 'Іван', patronymic: 'Олексійович', birth_date: '1990-05-01' }],
    },
    { ...base, line: 4, status: 'invalid', surname: null, birth_date: '31.02.1990', error: 'Помилка у прізвищі' },
  ],
};

async function renderImport(permissions = ['person:read', 'person:create', 'person:update']) {
  signIn({ id: 1, login: 'admin' });
  await render(PersonImport, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    configureTestBed: withPermissions(permissions),
  });
  return userEvent.setup();
}

async function upload(user: ReturnType<typeof userEvent.setup>, file = new File(['x'], 'people.csv', { type: 'text/csv' })) {
  await user.upload(screen.getByLabelText('Файл CSV'), file);
}

describe('PersonImport', () => {
  it('shows what the file contains and imports it once every conflict is decided', async () => {
    const user = await renderImport();
    await upload(user);
    const req = await expectRequest(PREVIEW);
    expect((req.request.body as FormData).get('file')).toHaveProperty('name', 'people.csv');
    req.flush(preview);

    for (const name of ['Усі: 3', 'Нові: 1', 'Конфлікти: 1', 'Помилки: 1']) {
      expect(await screen.findByRole('radio', { name })).toBeInTheDocument();
    }
    expect(screen.getByText('У системі: Петренко Іван Олексійович, 01.05.1990 (ID 5)')).toBeInTheDocument();
    expect(screen.getByText('Помилка у прізвищі')).toBeInTheDocument();
    expect(screen.getByText('31.02.1990')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Імпортувати' })).toBeDisabled();

    await user.click(screen.getByRole('combobox', { name: 'Дія для рядка 3' }));
    await user.click(await screen.findByRole('option', { name: /Оновити: Петренко/ }));
    expect(screen.getByText('Буде створено: 1, оновлено: 1, пропущено: 1')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Імпортувати' }));

    const confirm = await expectRequest('/api/v1/people/import');
    expect(confirm.request.body).toEqual({
      rows: [
        { person_id: null, person: { surname: 'Шевчук', name: 'Олена', patronymic: null, birth_date: '1995-03-04' } },
        { person_id: 5, person: { surname: 'Петренко', name: 'Іван', patronymic: null, birth_date: null } },
      ],
    });
    confirm.flush({ created: 1, updated: 1 });
    expect(await screen.findByText(/Імпорт завершено. Створено: 1, оновлено: 1/)).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it('decides all conflicts at once and filters by status', async () => {
    const user = await renderImport();
    await upload(user);
    (await expectRequest(PREVIEW)).flush(preview);

    const bulk = await screen.findByRole('group', { name: 'Дія для всіх невирішених' });
    await user.click(within(bulk).getByRole('button', { name: 'Створити нових' }));
    expect(screen.getByText('Буде створено: 2, оновлено: 0, пропущено: 1')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Імпортувати' })).toBeEnabled();

    await user.click(screen.getByRole('radio', { name: 'Конфлікти: 1' }));
    expect(screen.getByText('Петренко Іван')).toBeInTheDocument();
    expect(screen.queryByText('Шевчук Олена')).not.toBeInTheDocument();
  });

  it('shows why a file was rejected, without sending one that is too large', async () => {
    const user = await renderImport();
    await upload(user);
    (await expectRequest(PREVIEW)).flush(...errorResponse(400, 'Файл не містить жодного запису'));
    expect(await screen.findByRole('alert')).toHaveTextContent('Файл не містить жодного запису');

    await upload(user, new File([new Uint8Array(2 * 1024 * 1024 + 1)], 'big.csv', { type: 'text/csv' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Файл завеликий');
    TestBed.inject(HttpTestingController).expectNone(PREVIEW);
  });

  it('keeps the decisions when the import fails', async () => {
    const user = await renderImport();
    await upload(user);
    (await expectRequest(PREVIEW)).flush({ ...preview, rows: [base] });
    await user.click(await screen.findByRole('button', { name: 'Імпортувати' }));
    (await expectRequest('/api/v1/people/import')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося імпортувати дані');
    expect(screen.getByRole('button', { name: 'Імпортувати' })).toBeEnabled();
  });

  it('needs all three permissions', async () => {
    await renderImport(['person:read', 'person:create']);
    expect(screen.getByRole('button', { name: 'Вибрати файл' })).toBeDisabled();
  });
});
