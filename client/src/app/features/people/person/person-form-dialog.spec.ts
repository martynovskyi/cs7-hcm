import { fireEvent, render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { dialogProviders } from '@/features/iam/account/dialog-test-utils';
import { errorResponse, expectRequest } from '../../../../test/helpers';
import { PersonFormDialog, type PersonFormDialogData } from './person-form-dialog';

async function renderDialog(data: PersonFormDialogData = {}) {
  const { dialogRef, providers } = dialogProviders(data);
  await render(PersonFormDialog, { providers });
  return { dialogRef, user: userEvent.setup() };
}

const person = { id: 5, surname: 'Петренко', name: 'Іван', patronymic: 'Олексійович', birth_date: '1990-05-01' };

describe('PersonFormDialog', () => {
  it('creates a person, sending null for empty optional fields', async () => {
    const { dialogRef, user } = await renderDialog();
    expect(screen.getByRole('heading', { name: 'Нова людина' })).toBeInTheDocument();

    await user.type(screen.getByRole('textbox', { name: 'Прізвище' }), 'Шевчук');
    await user.type(screen.getByRole('textbox', { name: "Ім'я" }), 'Олена');
    await user.click(screen.getByRole('button', { name: 'Створити' }));

    const req = await expectRequest({ method: 'POST', url: '/api/v1/people' });
    expect(req.request.body).toEqual({ surname: 'Шевчук', name: 'Олена', patronymic: null, birth_date: null });
    expect(dialogRef.disableClose).toBe(true);
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('edits a person', async () => {
    const { dialogRef, user } = await renderDialog({ person });
    expect(screen.getByRole('heading', { name: 'Редагувати дані людини' })).toBeInTheDocument();
    expect(screen.getByLabelText('Дата народження')).toHaveValue('1990-05-01');

    await user.clear(screen.getByRole('textbox', { name: 'По батькові' }));
    fireEvent.input(screen.getByLabelText('Дата народження'), { target: { value: '1991-06-02' } });
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));

    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/people/5' });
    expect(req.request.body).toEqual({ surname: 'Петренко', name: 'Іван', patronymic: null, birth_date: '1991-06-02' });
    req.flush({});
    expect(dialogRef.close).toHaveBeenCalledWith(true);
  });

  it('does not drop a half-typed birth date silently', async () => {
    const { dialogRef, user } = await renderDialog({ person });
    Object.defineProperty(screen.getByLabelText('Дата народження'), 'validity', { value: { badInput: true } });
    await user.click(screen.getByRole('button', { name: 'Зберегти' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Некоректна дата народження');
    expect(dialogRef.disableClose).toBe(false);
  });

  it('shows the server error, or a generic one, and stays open', async () => {
    const { dialogRef, user } = await renderDialog();
    await user.click(screen.getByRole('button', { name: 'Створити' }));
    (await expectRequest('/api/v1/people')).flush(...errorResponse(400, 'Прізвище має містити від 1 до 255 символів'));
    expect(await screen.findByRole('alert')).toHaveTextContent('Прізвище має містити від 1 до 255 символів');

    await user.click(screen.getByRole('button', { name: 'Створити' }));
    (await expectRequest('/api/v1/people')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося зберегти дані');
    expect(dialogRef.close).not.toHaveBeenCalled();
    expect(dialogRef.disableClose).toBe(false);
  });
});
