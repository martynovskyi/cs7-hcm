import { fireEvent, render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { formatDate } from '@/shared/format-date';
import { dialogProviders } from '@/features/iam/account/dialog-test-utils';
import { errorResponse, expectRequest } from '../../../../test/helpers';
import type { Department } from '../department/department.types';
import type { Position } from '../position/position.types';
import { EmploymentFormDialog, type EmploymentFormDialogData } from './employment-form-dialog';
import type { Employment } from './employment.types';

const person = { id: 5, surname: 'Петренко', name: 'Іван', patronymic: null };
const employment: Employment = {
  id: 10,
  person,
  positions: [{ position: { id: 3, name: 'Бухгалтер', status: 'active' }, department: null, fte: 50, start_date: '2026-01-01', end_date: null, status: 'current' }],
  start_date: '2026-01-01',
  end_date: null,
  status: 'current',
};
const positions: Position[] = [
  { id: 3, name: 'Бухгалтер', status: 'active' },
  { id: 4, name: 'Юрист', status: 'active' },
];
const departments: Department[] = [
  { id: 6, name: 'Бухгалтерія', short_name: null, status: 'active' },
  { id: 7, name: 'Архів', short_name: null, status: 'inactive' },
];
const PEOPLE = '/api/v1/people?page=1&limit=10&sort=full_name&order=asc';

async function renderDialog(data: EmploymentFormDialogData, options = positions) {
  const { dialogRef, providers } = dialogProviders(data);
  await render(EmploymentFormDialog, { providers });
  (await expectRequest('/api/v1/positions')).flush(options);
  (await expectRequest('/api/v1/departments')).flush(departments);
  return { dialogRef, user: userEvent.setup() };
}

function setDate(label: string, value: string) {
  fireEvent.input(screen.getByLabelText(label), { target: { value: formatDate(value) } });
}

describe('EmploymentFormDialog', () => {
  it('hires the given person', async () => {
    const { dialogRef, user } = await renderDialog({ person });
    expect(screen.getByRole('heading', { name: 'Прийняти на роботу' })).toBeInTheDocument();
    expect(screen.getByRole('cell', { name: 'Петренко Іван' })).toBeInTheDocument();

    await user.click(screen.getByRole('combobox', { name: 'Посада 1' }));
    await user.click(await screen.findByRole('option', { name: 'Юрист' }));
    setDate('Перший день 1', '2026-02-01');
    await user.click(screen.getByRole('button', { name: 'Прийняти' }));

    const req = await expectRequest({ method: 'POST', url: '/api/v1/people/5/employments' });
    expect(req.request.body).toEqual({ positions: [{ position_id: 4, department_id: null, fte: 100, start_date: '2026-02-01', end_date: null }] });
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
    expect(screen.getByLabelText('Перший день 1')).toHaveValue('01.01.2026');

    setDate('Останній день 1', '2026-03-31');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/employments/10' });
    expect(req.request.body).toEqual({ positions: [{ position_id: 3, department_id: null, fte: 50, start_date: '2026-01-01', end_date: '2026-03-31' }] });
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('sends an unknown start date as null, and the changed fte', async () => {
    const { user } = await renderDialog({ employment });
    const fte = screen.getByRole('spinbutton', { name: 'Ставка 1, %' });
    expect(fte).toHaveValue(50);
    await user.clear(fte);
    await user.type(fte, '150');
    setDate('Перший день 1', '');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    const req = await expectRequest('/api/v1/employments/10');
    expect(req.request.body).toEqual({ positions: [{ position_id: 3, department_id: null, fte: 150, start_date: null, end_date: null }] });
  });

  it('splits the time between two jobs, then goes back to one', async () => {
    const { user } = await renderDialog({ employment });
    expect(screen.queryByRole('button', { name: 'Прибрати посаду 1' })).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Додати посаду' }));
    expect(screen.getByRole('spinbutton', { name: 'Ставка 2, %' })).toHaveValue(50);
    expect(screen.getByText('Разом без завершених: 100%')).toBeInTheDocument();
    await user.click(screen.getByRole('combobox', { name: 'Посада 2' }));
    await user.click(await screen.findByRole('option', { name: 'Юрист' }));

    const save = screen.getByRole('button', { name: 'Зберегти' });
    await user.click(save);
    const both = await expectRequest('/api/v1/employments/10');
    expect(both.request.body.positions).toEqual([
      { position_id: 3, department_id: null, fte: 50, start_date: '2026-01-01', end_date: null },
      { position_id: 4, department_id: null, fte: 50, start_date: null, end_date: null },
    ]);
    both.flush(...errorResponse(500));

    await user.click(await screen.findByRole('button', { name: 'Прибрати посаду 1' }));
    await user.click(save);
    const one = await expectRequest('/api/v1/employments/10');
    expect(one.request.body.positions).toEqual([{ position_id: 4, department_id: null, fte: 50, start_date: null, end_date: null }]);
  });

  it('moves to another position after the first one ends', async () => {
    const { user } = await renderDialog({ employment });
    setDate('Останній день 1', '2026-03-31');
    await user.click(screen.getByRole('button', { name: 'Додати посаду' }));
    // The one that has ended leaves the whole time free.
    expect(screen.getByRole('spinbutton', { name: 'Ставка 2, %' })).toHaveValue(100);
    expect(screen.getByText('Разом без завершених: 100%')).toBeInTheDocument();
    await user.click(screen.getByRole('combobox', { name: 'Посада 2' }));
    await user.click(await screen.findByRole('option', { name: 'Юрист' }));
    setDate('Перший день 2', '2026-04-01');
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    const req = await expectRequest('/api/v1/employments/10');
    expect(req.request.body.positions).toEqual([
      { position_id: 3, department_id: null, fte: 50, start_date: '2026-01-01', end_date: '2026-03-31' },
      { position_id: 4, department_id: null, fte: 100, start_date: '2026-04-01', end_date: null },
    ]);
  });

  it('sets and clears the department', async () => {
    const { user } = await renderDialog({ employment });
    const save = screen.getByRole('button', { name: 'Зберегти' });
    for (const [option, id] of [['Бухгалтерія', 6], ['Без підрозділу', null]] as const) {
      await user.click(screen.getByRole('combobox', { name: 'Підрозділ 1' }));
      await user.click(await screen.findByRole('option', { name: option }));
      await user.click(save);
      const req = await expectRequest('/api/v1/employments/10');
      expect(req.request.body.positions).toEqual([{ position_id: 3, department_id: id, fte: 50, start_date: '2026-01-01', end_date: null }]);
      req.flush(...errorResponse(500));
      await screen.findByRole('alert');
    }
  });

  it('keeps the department when something else is edited', async () => {
    const { user } = await renderDialog({
      employment: { ...employment, positions: [{ ...employment.positions[0], department: departments[0] }] },
    });
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));
    const req = await expectRequest('/api/v1/employments/10');
    expect(req.request.body.positions).toEqual([{ position_id: 3, department_id: 6, fte: 50, start_date: '2026-01-01', end_date: null }]);
  });

  it('offers an inactive position only to the employment that has it', async () => {
    const options: Position[] = [{ ...positions[0], status: 'inactive' }, positions[1], { id: 5, name: 'Водій', status: 'inactive' }];
    const { user } = await renderDialog({ employment }, options);
    await user.click(screen.getByRole('combobox', { name: 'Посада 1' }));
    expect(await screen.findByRole('option', { name: 'Бухгалтер (неактивна)' })).toBeInTheDocument();
    expect(screen.getByRole('option', { name: 'Юрист' })).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: /Водій/ })).not.toBeInTheDocument();
  });

  it('offers an inactive department only to the employment that has it', async () => {
    const { user } = await renderDialog({
      employment: { ...employment, positions: [{ ...employment.positions[0], department: departments[1] }] },
    });
    await user.click(screen.getByRole('combobox', { name: 'Підрозділ 1' }));
    expect(await screen.findByRole('option', { name: 'Архів (неактивний)' })).toBeInTheDocument();
  });

  it('does not offer inactive departments to others', async () => {
    const { user } = await renderDialog({ person });
    await user.click(screen.getByRole('combobox', { name: 'Підрозділ 1' }));
    expect(await screen.findByRole('option', { name: 'Бухгалтерія' })).toBeInTheDocument();
    expect(screen.queryByRole('option', { name: /Архів/ })).not.toBeInTheDocument();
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
    fireEvent.input(screen.getByLabelText('Останній день 1'), { target: { value: '31.03' } });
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
