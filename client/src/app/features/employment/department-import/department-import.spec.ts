import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { DepartmentImport } from './department-import';
import type { ImportPreview, ImportRow } from './department-import.types';

const PREVIEW = '/api/v1/departments/import/preview';
const base: ImportRow = { line: 2, status: 'new', name: 'Канцелярія', short_name: 'КАНЦ', error: null, existing: null, duplicate_of: null };
const preview: ImportPreview = {
  rows: [
    base,
    { ...base, line: 3, name: 'Бібліотека' },
    { ...base, line: 4, status: 'existing', name: 'БУХГАЛТЕРІЯ', existing: { id: 3, name: 'Бухгалтерія', short_name: null, status: 'inactive' } },
    { ...base, line: 5, status: 'duplicate', name: 'канцелярія', duplicate_of: 2 },
    { ...base, line: 6, status: 'invalid', name: 'Задовга', error: 'Помилка у назві' },
  ],
};

async function renderImport(permissions = ['department:read', 'department:create']) {
  signIn({ id: 1, login: 'admin' });
  await render(DepartmentImport, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    configureTestBed: withPermissions(permissions),
  });
  return userEvent.setup();
}

async function upload(user: ReturnType<typeof userEvent.setup>, file = new File(['x'], 'departments.csv', { type: 'text/csv' })) {
  await user.upload(screen.getByLabelText('Файл CSV'), file);
}

describe('DepartmentImport', () => {
  it('shows what the file contains and creates the chosen new departments', async () => {
    const user = await renderImport();
    await upload(user);
    const req = await expectRequest(PREVIEW);
    expect((req.request.body as FormData).get('file')).toHaveProperty('name', 'departments.csv');
    req.flush(preview);

    for (const name of ['Усі: 5', 'Нові: 2', 'Вже існують: 1', 'Повтори у файлі: 1', 'Помилки: 1']) {
      expect(await screen.findByRole('radio', { name })).toBeInTheDocument();
    }
    for (const text of ['У системі: Бухгалтерія (неактивний)', 'Повторює рядок 2', 'Помилка у назві']) {
      expect(screen.getByText(text)).toBeInTheDocument();
    }
    expect(screen.getAllByRole('checkbox')).toHaveLength(2);
    expect(screen.getByText('Буде створено: 2, пропущено: 3')).toBeInTheDocument();

    await user.click(screen.getByRole('checkbox', { name: 'Створити підрозділ з рядка 3' }));
    expect(screen.getByText('Буде створено: 1, пропущено: 4')).toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Імпортувати' }));

    const confirm = await expectRequest('/api/v1/departments/import');
    expect(confirm.request.body).toEqual({ rows: [{ name: 'Канцелярія', short_name: 'КАНЦ' }] });
    confirm.flush({ created: 1 });
    expect(await screen.findByText(/Імпорт завершено. Створено: 1/)).toBeInTheDocument();
    expect(screen.queryByRole('table')).not.toBeInTheDocument();
  });

  it('filters by status', async () => {
    const user = await renderImport();
    await upload(user);
    (await expectRequest(PREVIEW)).flush(preview);
    await user.click(await screen.findByRole('radio', { name: 'Вже існують: 1' }));
    expect(screen.getByText('БУХГАЛТЕРІЯ')).toBeInTheDocument();
    expect(screen.queryByText('Бібліотека')).not.toBeInTheDocument();
  });

  it('has nothing to import without new departments', async () => {
    const user = await renderImport();
    await upload(user);
    (await expectRequest(PREVIEW)).flush({ rows: [base] });
    const checkbox = await screen.findByRole('checkbox', { name: 'Створити підрозділ з рядка 2' });
    await user.click(checkbox);
    expect(screen.getByRole('button', { name: 'Імпортувати' })).toBeDisabled();
    await user.click(checkbox);
    expect(screen.getByRole('button', { name: 'Імпортувати' })).toBeEnabled();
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

  it('keeps the choice when the import fails', async () => {
    const user = await renderImport();
    await upload(user);
    (await expectRequest(PREVIEW)).flush(preview);
    await user.click(await screen.findByRole('checkbox', { name: 'Створити підрозділ з рядка 3' }));
    await user.click(screen.getByRole('button', { name: 'Імпортувати' }));
    (await expectRequest('/api/v1/departments/import')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося імпортувати дані');
    expect(screen.getByText('Буде створено: 1, пропущено: 4')).toBeInTheDocument();
  });

  it('needs both permissions', async () => {
    await renderImport(['department:read']);
    expect(screen.getByRole('button', { name: 'Вибрати файл' })).toBeDisabled();
  });
});
