import { fireEvent, render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { dialogProviders } from '@/features/iam/account/dialog-test-utils';
import { errorResponse, expectRequest } from '../../../../test/helpers';
import { EmploymentFormDialog, type EmploymentFormDialogData } from './employment-form-dialog';
import type { Employment } from './employment.types';

const person = { id: 5, surname: 'Петренко', name: 'Іван', patronymic: null };
const employment: Employment = {
  id: 10,
  person,
  positions: [{ position: { id: 3, name: 'Бухгалтер' }, fte: 50 }],
  start_date: '2026-01-01',
  end_date: null,
  status: 'current',
};
const positions = [
  { id: 3, name: 'Бухгалтер' },
  { id: 4, name: 'Юрист' },
];
const PEOPLE = '/api/v1/people?page=1&limit=10&sort=full_name&order=asc';

async function renderDialog(data: EmploymentFormDialogData, options = positions) {
  const { dialogRef, providers } = dialogProviders(data);
  await render(EmploymentFormDialog, { providers });
  (await expectRequest('/api/v1/positions')).flush(options);
  return { dialogRef, user: userEvent.setup() };
}

function setDate(label: string, value: string) {
  fireEvent.input(screen.getByLabelText(label), { target: { value } });
}

describe('EmploymentFormDialog', () => {
  it('hires the given person', async () => {
    const { dialogRef, user } = await renderDialog({ person });
    expect(screen.getByRole('heading', { name: 'Прийняти на роботу' })).toBeInTheDocument();
    expect(screen.getByRole('cell', { name: 'Петренко Іван' })).toBeInTheDocument();

    await user.click(screen.getByRole('combobox', { name: 'Посада 1' }));
    await user.click(await screen.findByRole('option', { name: 'Юрист' }));
    setDate('Дата прийняття', '2026-02-01');
    await user.click(screen.getByRole('button', { name: 'Прийняти' }));

    const req = await expectRequest({ method: 'POST', url: '/api/v1/people/5/employments' });
    expect(req.request.body).toEqual({ positions: [{ position_id: 4, fte: 100 }], start_date: '2026-02-01', end_date: null });
    expect(dialogRef.disableClose).toBe(true);
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('lets the user find the person to hire', async () => {
    const { user } = await renderDialog({});
    (await expectRequest(PEOPLE)).flush({ data: [] });
    await user.click(screen.getByRole('button', { name: 'Прийняти' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Оберіть людину зі списку');

    const input = screen.getByRole('combobox', { name: 'Людина' });
    await user.type(input, 'пет');
    (await expectRequest(`${PEOPLE}&search=${encodeURIComponent('пет')}`)).flush({
      data: [{ ...person, birth_date: '1990-05-01' }],
    });
    await user.click(await screen.findByRole('option', { name: 'Петренко Іван, 01.05.1990' }));
    expect(input).toHaveValue('Петренко Іван');

    await user.click(screen.getByRole('button', { name: 'Прийняти' }));
    await expectRequest({ method: 'POST', url: '/api/v1/people/5/employments' });
  });

  it('dismisses by setting the end date', async () => {
    const { dialogRef, user } = await renderDialog({ employment });
    expect(screen.getByRole('heading', { name: 'Редагувати працевлаштування' })).toBeInTheDocument();
    expect(await screen.findByText('Бухгалтер')).toBeInTheDocument();
    expect(screen.getByLabelText('Дата прийняття')).toHaveValue('2026-01-01');

    setDate('Дата звільнення', '2026-03-31');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/employments/10' });
    expect(req.request.body).toEqual({ positions: [{ position_id: 3, fte: 50 }], start_date: '2026-01-01', end_date: '2026-03-31' });
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('sends an unknown start date as null, and the changed fte', async () => {
    const { user } = await renderDialog({ employment });
    const fte = screen.getByRole('spinbutton', { name: 'Ставка 1, %' });
    expect(fte).toHaveValue(50);
    await user.clear(fte);
    await user.type(fte, '150');
    setDate('Дата прийняття', '');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    const req = await expectRequest('/api/v1/employments/10');
    expect(req.request.body).toEqual({ positions: [{ position_id: 3, fte: 150 }], start_date: null, end_date: null });
  });

  it('splits the time between two jobs, then goes back to one', async () => {
    const { user } = await renderDialog({ employment });
    expect(screen.queryByRole('button', { name: 'Прибрати посаду 1' })).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Додати посаду' }));
    expect(screen.getByRole('spinbutton', { name: 'Ставка 2, %' })).toHaveValue(50);
    expect(screen.getByText('Разом: 100%')).toBeInTheDocument();
    await user.click(screen.getByRole('combobox', { name: 'Посада 2' }));
    await user.click(await screen.findByRole('option', { name: 'Юрист' }));

    const save = screen.getByRole('button', { name: 'Зберегти' });
    await user.click(save);
    const both = await expectRequest('/api/v1/employments/10');
    expect(both.request.body.positions).toEqual([
      { position_id: 3, fte: 50 },
      { position_id: 4, fte: 50 },
    ]);
    both.flush(...errorResponse(500));

    await user.click(await screen.findByRole('button', { name: 'Прибрати посаду 1' }));
    await user.click(save);
    const one = await expectRequest('/api/v1/employments/10');
    expect(one.request.body.positions).toEqual([{ position_id: 4, fte: 50 }]);
  });

  it('rejects a fractional fte', async () => {
    const { dialogRef, user } = await renderDialog({ employment });
    await user.type(screen.getByRole('spinbutton', { name: 'Ставка 1, %' }), '.5');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Ставка має бути цілим числом від 1 до 200 %');
    expect(dialogRef.disableClose).toBe(false);
  });

  it('does not drop a half-typed date silently', async () => {
    const { dialogRef, user } = await renderDialog({ employment });
    Object.defineProperty(screen.getByLabelText('Дата звільнення'), 'validity', { value: { badInput: true } });
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Некоректна дата');
    expect(dialogRef.disableClose).toBe(false);
  });

  it('shows the server error and stays open', async () => {
    const { dialogRef, user } = await renderDialog({ employment });
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    (await expectRequest('/api/v1/employments/10')).flush(...errorResponse(409, 'Людина вже працює на цій посаді'));
    expect(await screen.findByRole('alert')).toHaveTextContent('Людина вже працює на цій посаді');
    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(dialogRef.disableClose).toBe(false);
  });

  it('says where to add positions when there are none', async () => {
    await renderDialog({ person }, []);
    expect(await screen.findByText('Спочатку додайте посади на сторінці «Посади».')).toBeInTheDocument();
  });
});
