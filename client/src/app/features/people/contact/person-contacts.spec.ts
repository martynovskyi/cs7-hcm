import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { render, screen, waitFor, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { errorResponse, expectRequest, signIn, withPermissions } from '../../../../test/helpers';
import type { Contact } from './contact.types';
import { PersonContacts } from './person-contacts';

const URL = '/api/v1/people/5/contacts';
const own: Contact = {
  id: 1,
  relative_name: null,
  kinship: null,
  type: 'phone',
  value: '+380440000001',
  note: 'після 18:00',
  is_primary: true,
};
const mother: Contact = {
  id: 2,
  relative_name: 'Петренко Марія',
  kinship: 'мати',
  type: 'messenger',
  value: '@maria',
  note: null,
  is_primary: false,
};

async function renderPage(contacts: Contact[] = [own, mother], permissions = ['person:read', 'person:update']) {
  signIn({ id: 1, login: 'admin' });
  await render(PersonContacts, {
    providers: [provideHttpClient(), provideHttpClientTesting()],
    inputs: { personId: 5 },
    configureTestBed: withPermissions(permissions),
  });
  (await expectRequest(URL)).flush(contacts);
  return userEvent.setup();
}

describe('PersonContacts', () => {
  it('shows own contacts apart from those of relatives', async () => {
    await renderPage(undefined, ['person:read']);

    const contacts = within(await screen.findByRole('region', { name: 'Контакти' }));
    expect(contacts.getByRole('link', { name: '+380 44 000 00 01' })).toHaveAttribute('href', 'tel:+380440000001');
    expect(contacts.getByText('Основний')).toBeInTheDocument();
    expect(contacts.getByRole('cell', { name: 'після 18:00' })).toBeInTheDocument();
    expect(contacts.queryByText('@maria')).not.toBeInTheDocument();

    const relatives = within(screen.getByRole('region', { name: 'Резервні контакти родичів' }));
    expect(relatives.getByRole('cell', { name: 'Петренко Марія мати' })).toBeInTheDocument();
    expect(relatives.getByRole('cell', { name: '@maria' })).toBeInTheDocument();
    expect(relatives.queryByText('Основний')).not.toBeInTheDocument();

    for (const button of screen.getAllByRole('button')) expect(button).toBeDisabled();
  });

  it('says when nothing is recorded', async () => {
    await renderPage([]);
    expect(await screen.findByText('Контактів ще не записано')).toBeInTheDocument();
    expect(screen.getByText('Контактів родичів ще не записано')).toBeInTheDocument();
  });

  it('reports a failed load', async () => {
    signIn({ id: 1, login: 'admin' });
    await render(PersonContacts, {
      providers: [provideHttpClient(), provideHttpClientTesting()],
      inputs: { personId: 5 },
    });
    (await expectRequest(URL)).flush(...errorResponse(500));
    expect(await screen.findByRole('alert')).toHaveTextContent('Не вдалося завантажити контакти');
  });

  it('adds an own contact and reloads', async () => {
    const user = await renderPage();
    await user.click(await screen.findByRole('button', { name: 'Додати контакт' }));
    const dialog = within(await screen.findByRole('dialog'));
    expect(dialog.queryByRole('textbox', { name: "Ім'я родича" })).not.toBeInTheDocument();

    await user.click(dialog.getByRole('combobox', { name: 'Вид' }));
    await user.click(await screen.findByRole('option', { name: 'Електронна пошта' }));
    await user.type(dialog.getByRole('textbox', { name: 'Контакт' }), 'ivan@Example.com');
    await user.click(dialog.getByRole('checkbox', { name: 'Основний' }));
    await user.click(dialog.getByRole('button', { name: 'Додати' }));
    const req = await expectRequest({ method: 'POST', url: URL });
    expect(req.request.body).toEqual({
      relative_name: null,
      kinship: null,
      type: 'email',
      value: 'ivan@example.com',
      note: null,
      is_primary: true,
    });
    req.flush(...errorResponse(400, 'Некоректна електронна пошта'));
    expect(await dialog.findByRole('alert')).toHaveTextContent('Некоректна електронна пошта');

    await user.click(dialog.getByRole('button', { name: 'Додати' }));
    (await expectRequest({ method: 'POST', url: URL })).flush({});
    await expectRequest({ method: 'GET', url: URL });
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
    // The old data stays while the new one loads.
    expect(screen.getByText('+380 44 000 00 01')).toBeInTheDocument();
  });

  it('formats a phone after it is entered and does not send a wrong one', async () => {
    const user = await renderPage();
    await user.click(await screen.findByRole('button', { name: 'Додати контакт' }));
    const dialog = within(await screen.findByRole('dialog'));
    const value = dialog.getByRole('textbox', { name: 'Контакт' });
    expect(value).toHaveAttribute('inputmode', 'tel');

    await user.type(value, '044 000');
    await user.click(dialog.getByRole('button', { name: 'Додати' }));
    // Six digits are an internal number; seven are too few for a full one.
    (await expectRequest({ method: 'POST', url: URL })).flush(...errorResponse(500));
    await user.type(value, '0');
    await user.click(dialog.getByRole('button', { name: 'Додати' }));
    expect(await dialog.findByRole('alert')).toHaveTextContent('Некоректний номер телефону');

    await user.type(value, '002');
    await user.tab();
    expect(value).toHaveValue('+380 44 000 00 02');
    await user.click(dialog.getByRole('button', { name: 'Додати' }));
    const req = await expectRequest({ method: 'POST', url: URL });
    expect(req.request.body).toMatchObject({ type: 'phone', value: '+380440000002' });
  });

  it('starts an empty phone with +380 and removes it if nothing follows', async () => {
    const user = await renderPage();
    await user.click(await screen.findByRole('button', { name: 'Додати контакт' }));
    const dialog = within(await screen.findByRole('dialog'));
    const value = dialog.getByRole('textbox', { name: 'Контакт' });
    expect(value).toHaveValue('');
    await user.click(value);
    expect(value).toHaveValue('+380 ');
    await user.tab();
    expect(value).toHaveValue('');

    await user.type(value, '440000002');
    await user.tab();
    expect(value).toHaveValue('+380 44 000 00 02');

    await user.clear(value);
    await user.tab();
    await user.click(dialog.getByRole('combobox', { name: 'Вид' }));
    await user.click(await screen.findByRole('option', { name: 'Електронна пошта' }));
    await user.click(value);
    expect(value).toHaveValue('');
  });

  it('checks the value against the chosen type', async () => {
    const user = await renderPage();
    await user.click(await screen.findByRole('button', { name: 'Додати контакт' }));
    const dialog = within(await screen.findByRole('dialog'));
    await user.type(dialog.getByRole('textbox', { name: 'Контакт' }), '@ivan');
    await user.click(dialog.getByRole('combobox', { name: 'Вид' }));
    await user.click(await screen.findByRole('option', { name: 'Месенджер' }));
    expect(dialog.getByText(/Назву месенджера вкажіть у примітці/)).toBeInTheDocument();
    await user.click(dialog.getByRole('button', { name: 'Додати' }));
    const req = await expectRequest({ method: 'POST', url: URL });
    expect(req.request.body).toMatchObject({ type: 'messenger', value: '@ivan' });
  });

  it('does not save a contact of a relative without their name', async () => {
    const user = await renderPage();
    await user.click(await screen.findByRole('button', { name: 'Додати контакт родича' }));
    const dialog = within(await screen.findByRole('dialog'));
    await user.type(dialog.getByRole('textbox', { name: 'Контакт' }), '440000003');
    await user.click(dialog.getByRole('button', { name: 'Додати' }));
    expect(await dialog.findByRole('alert')).toHaveTextContent("Вкажіть ім'я родича");

    await user.type(dialog.getByRole('textbox', { name: "Ім'я родича" }), 'Олена');
    await user.type(dialog.getByRole('textbox', { name: 'Ким доводиться' }), 'сестра');
    await user.click(dialog.getByRole('button', { name: 'Додати' }));
    const req = await expectRequest({ method: 'POST', url: URL });
    expect(req.request.body).toMatchObject({ relative_name: 'Олена', kinship: 'сестра', type: 'phone', value: '+380440000003' });
  });

  it('edits a contact, starting from its data', async () => {
    const user = await renderPage();
    await user.click(await screen.findByRole('button', { name: 'Редагувати контакт @maria' }));
    const dialog = within(await screen.findByRole('dialog'));
    await user.type(dialog.getByRole('textbox', { name: 'Примітка' }), 'Telegram');
    await user.click(dialog.getByRole('button', { name: 'Зберегти' }));
    const req = await expectRequest({ method: 'PATCH', url: '/api/v1/contacts/2' });
    expect(req.request.body).toEqual({
      relative_name: 'Петренко Марія',
      kinship: 'мати',
      type: 'messenger',
      value: '@maria',
      note: 'Telegram',
      is_primary: false,
    });
  });

  it('deletes a contact after confirmation', async () => {
    const user = await renderPage();
    await user.click(await screen.findByRole('button', { name: 'Видалити контакт @maria' }));
    const dialog = await screen.findByRole('dialog');
    expect(dialog).toHaveTextContent('Контакт @maria (Петренко Марія) буде видалено назавжди.');
    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url: '/api/v1/contacts/2' })).flush(...errorResponse(500));
    expect(await within(dialog).findByRole('alert')).toHaveTextContent('Не вдалося видалити контакт');
    await user.click(within(dialog).getByRole('button', { name: 'Видалити' }));
    (await expectRequest({ method: 'DELETE', url: '/api/v1/contacts/2' })).flush(null);
    await expectRequest(URL);
    await waitFor(() => expect(screen.queryByRole('dialog')).not.toBeInTheDocument());
  });
});
