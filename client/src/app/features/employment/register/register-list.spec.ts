import { render, screen, within } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import type { RegisterEntry } from './register';
import { RegisterList, type RegisterWords } from './register-list';

const words: RegisterWords = {
  searchPlaceholder: 'Назва',
  inactive: 'Неактивний',
  activate: 'Зробити активним',
  deactivate: 'Зробити неактивним',
  empty: 'Ще немає',
  noneWithStatus: 'Немає з таким станом',
};
const entries: RegisterEntry[] = [
  { id: 1, name: 'Архів', short_name: null, status: 'inactive' },
  { id: 2, name: 'Відділ кадрів', short_name: 'ВК', status: 'active' },
  { id: 3, name: 'Відділ продажу', short_name: null, status: 'active' },
];

async function renderList(inputs: Partial<{ entries: RegisterEntry[]; canUpdate: boolean; canDelete: boolean; emptyHint: string }> = {}) {
  const on = { edited: vi.fn(), statusToggled: vi.fn(), deleted: vi.fn() };
  await render(RegisterList<RegisterEntry>, { inputs: { entries, words, canUpdate: true, canDelete: true, ...inputs }, on });
  return { on, user: userEvent.setup() };
}

describe('RegisterList', () => {
  it('lists the active entries by letter and switches the status', async () => {
    const { user } = await renderList();
    expect(screen.getAllByRole('heading').map((h) => h.textContent)).toEqual(['В']);
    expect(screen.getAllByRole('listitem')).toHaveLength(2);
    expect(screen.getByText('ВК')).toBeInTheDocument();

    await user.click(screen.getByRole('radio', { name: 'Неактивні: 1' }));
    expect(within(screen.getByRole('listitem')).getByText('Неактивний')).toBeInTheDocument();
    await user.click(screen.getByRole('radio', { name: 'Усі: 3' }));
    expect(screen.getAllByRole('heading').map((h) => h.textContent)).toEqual(['А', 'В']);
  });

  it('searches, counting the matches of every status', async () => {
    const { user } = await renderList();
    await user.type(screen.getByRole('searchbox', { name: 'Пошук' }), 'архів');
    expect(screen.getByText('Нічого не знайдено за запитом «архів»')).toBeInTheDocument();
    expect(screen.getByRole('radio', { name: 'Активні: 0' })).toBeInTheDocument();
    expect(screen.getByRole('radio', { name: 'Неактивні: 1' })).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: 'Очистити пошук' }));
    expect(screen.getByRole('searchbox', { name: 'Пошук' })).toHaveValue('');
    expect(screen.getAllByRole('listitem')).toHaveLength(2);
  });

  it('edits by name or from the menu, which also changes the status and deletes', async () => {
    const { on, user } = await renderList();
    await user.click(screen.getByRole('button', { name: 'Редагувати Відділ кадрів' }));
    for (const name of ['Редагувати', 'Зробити неактивним', 'Видалити']) {
      await user.click(screen.getByRole('button', { name: 'Дії: Відділ кадрів' }));
      await user.click(await screen.findByRole('menuitem', { name }));
    }
    expect(on.edited).toHaveBeenCalledTimes(2);
    for (const handler of Object.values(on)) expect(handler).toHaveBeenLastCalledWith(entries[1]);
  });

  it('allows only what the user may do', async () => {
    const { user } = await renderList({ canUpdate: false });
    expect(screen.queryByRole('button', { name: 'Редагувати Відділ кадрів' })).not.toBeInTheDocument();
    await user.click(screen.getByRole('button', { name: 'Дії: Відділ кадрів' }));
    expect(await screen.findByRole('menuitem', { name: 'Редагувати' })).toBeDisabled();
    expect(screen.getByRole('menuitem', { name: 'Зробити неактивним' })).toBeDisabled();
    expect(screen.getByRole('menuitem', { name: 'Видалити' })).toBeEnabled();
  });

  it('has no usable menu for a reader', async () => {
    await renderList({ canUpdate: false, canDelete: false });
    expect(screen.getByRole('button', { name: 'Дії: Відділ кадрів' })).toBeDisabled();
  });

  it('says when there is nothing, or nothing with the status', async () => {
    await renderList({ entries: [], emptyHint: 'Створіть перший' });
    expect(screen.getByText('Ще немає')).toBeInTheDocument();
    expect(screen.getByText('Створіть перший')).toBeInTheDocument();
    expect(screen.queryByRole('searchbox')).not.toBeInTheDocument();
  });

  it('says when none has the chosen status', async () => {
    await renderList({ entries: [entries[0]] });
    expect(screen.getByText('Немає з таким станом')).toBeInTheDocument();
  });
});
