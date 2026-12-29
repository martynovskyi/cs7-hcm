import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { render, screen, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { formatDateTime } from '@/shared/format-date';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import { PersonDetail } from './person-detail';
import type { PersonDetailData } from './person.types';

const person: PersonDetailData = {
  id: 5,
  surname: 'Петренко',
  name: 'Іван',
  patronymic: null,
  birth_date: '1990-05-01',
  created_at: '2026-01-02T10:00:00Z',
  created_by: 1,
  updated_at: '2026-02-03T11:30:00Z',
  updated_by: 2,
};

async function renderDetail(permissions = ['person:read', 'person:update', 'person:delete']) {
  signIn({ id: 1, login: 'admin' });
  await render(PersonDetail, {
    providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    inputs: { id: '5' },
    configureTestBed: withPermissions(permissions),
  });
  const navigate = vi.spyOn(TestBed.inject(Router), 'navigate').mockResolvedValue(true);
  return { navigate, user: userEvent.setup() };
}

function valueOf(label: string): HTMLElement {
  return screen.getByRole('rowheader', { name: label }).nextElementSibling as HTMLElement;
}

describe('PersonDetail', () => {
  it('shows the general data', async () => {
    await renderDetail();
    (await expectRequest('/api/v1/people/5')).flush(person);

    expect(await screen.findByRole('rowheader', { name: 'Прізвище' })).toBeInTheDocument();
    expect(valueOf('Прізвище')).toHaveTextContent('Петренко');
    expect(valueOf("Ім'я")).toHaveTextContent('Іван');
    expect(valueOf('По батькові')).toHaveTextContent('—');
    expect(valueOf('Дата народження')).toHaveTextContent('01.05.1990');
    expect(valueOf('Оновлено')).toHaveTextContent(`${formatDateTime(person.updated_at)} (ID 2)`);
    const breadcrumbs = screen.getByRole('navigation', { name: 'Навігаційний ланцюжок' });
    expect(within(breadcrumbs).getByRole('link', { name: 'Люди' })).toHaveAttribute('href', '/people');
    expect(within(breadcrumbs).getByText('Петренко Іван')).toBeInTheDocument();
  });

  it('shows the contacts', async () => {
    await renderDetail();
    (await expectRequest('/api/v1/people/5')).flush(person);
    (await expectRequest('/api/v1/people/5/contacts')).flush([]);
    expect(await screen.findByRole('region', { name: 'Контакти' })).toBeInTheDocument();
  });

  it('opens the employments page', async () => {
    const { navigate, user } = await renderDetail(['person:read', 'employment:read']);
    (await expectRequest('/api/v1/people/5')).flush(person);
    await user.click(await screen.findByRole('button', { name: 'Працевлаштування' }));
    expect(navigate).toHaveBeenCalledWith(['/people', 5, 'employments']);
  });

  it('reports a missing person with a link back to the list', async () => {
    await renderDetail();
    (await expectRequest('/api/v1/people/5')).flush(...errorResponse(404));
    const alert = await screen.findByRole('alert');
    expect(alert).toHaveTextContent('Людину не знайдено');
    expect(within(alert).getByRole('link', { name: 'До списку' })).toHaveAttribute('href', '/people');
  });

  it('reports other load failures', async () => {
    await renderDetail();
    (await expectRequest('/api/v1/people/5')).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити дані');
  });

  it('disables actions without their permissions', async () => {
    await renderDetail(['person:read']);
    (await expectRequest('/api/v1/people/5')).flush(person);
    expect(await screen.findByRole('button', { name: 'Редагувати' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Видалити' })).toBeDisabled();
    expect(screen.getByRole('button', { name: 'Працевлаштування' })).toBeDisabled();
  });

  it('reloads after editing', async () => {
    const { user } = await renderDetail();
    (await expectRequest('/api/v1/people/5')).flush(person);
    await user.click(await screen.findByRole('button', { name: 'Редагувати' }));
    await user.click(await screen.findByRole('button', { name: 'Зберегти' }));
    (await expectRequest({ method: 'PATCH', url: '/api/v1/people/5' })).flush({});

    (await expectRequest({ method: 'GET', url: '/api/v1/people/5' })).flush({ ...person, surname: 'Шевчук' });
    expect(await screen.findByRole('status')).toHaveTextContent('Дані оновлено');
    expect(await screen.findByText('Шевчук')).toBeInTheDocument();
  });

  it('deletes after confirmation and returns to the list', async () => {
    const { navigate, user } = await renderDetail();
    (await expectRequest('/api/v1/people/5')).flush(person);
    await user.click(await screen.findByRole('button', { name: 'Видалити' }));

    const dialog = await screen.findByRole('dialog');
    expect(dialog).toHaveTextContent('Петренко Іван');
    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url: '/api/v1/people/5' })).flush(...errorResponse(500));
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Не вдалося видалити людину');
    expect(navigate).not.toHaveBeenCalled();

    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url: '/api/v1/people/5' })).flush(null);
    await vi.waitFor(() => expect(navigate).toHaveBeenCalledWith(['/people']));
  });
});
