import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { EditableAttributeRow, type SaveAttribute } from './editable-attribute-row';

async function renderRow(props: { onSave?: SaveAttribute; editable?: boolean; disabled?: boolean; options?: unknown; hint?: string } = {}) {
  const onSave = props.onSave ?? vi.fn<SaveAttribute>().mockResolvedValue(null);
  await render(
    `<table><tbody><tr app-editable-attribute-row label="Назва" value="Стара" [editable]="editable" [disabled]="disabled" [options]="options" [hint]="hint" [onSave]="onSave"></tr></tbody></table>`,
    {
      imports: [EditableAttributeRow],
      componentProperties: { onSave, editable: props.editable ?? true, disabled: props.disabled ?? false, options: props.options, hint: props.hint },
    },
  );
  return { onSave, user: userEvent.setup() };
}

describe('EditableAttributeRow', () => {
  it('shows the value with an edit button when editable', async () => {
    await renderRow();
    expect(screen.getByRole('rowheader', { name: 'Назва' })).toBeInTheDocument();
    expect(screen.getByText('Стара')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Редагувати назва' })).toBeEnabled();
  });

  it('has no edit button when not editable', async () => {
    await renderRow({ editable: false });
    expect(screen.queryByRole('button', { name: 'Редагувати назва' })).not.toBeInTheDocument();
  });

  it('disables the edit button when disabled', async () => {
    await renderRow({ disabled: true });
    expect(screen.getByRole('button', { name: 'Редагувати назва' })).toBeDisabled();
  });

  it('saves the edited value and leaves edit mode', async () => {
    const { onSave, user } = await renderRow({ hint: 'Підказка' });
    await user.click(screen.getByRole('button', { name: 'Редагувати назва' }));
    expect(screen.getByText('Підказка')).toBeInTheDocument();
    const input = screen.getByRole('textbox', { name: 'Назва' });
    await user.clear(input);
    await user.type(input, 'Нова');
    await user.click(screen.getByRole('button', { name: 'Зберегти назва' }));

    expect(onSave).toHaveBeenCalledWith('Нова');
    expect(await screen.findByRole('button', { name: 'Редагувати назва' })).toBeInTheDocument();
  });

  it('shows the save error and stays in edit mode', async () => {
    const { user } = await renderRow({ onSave: vi.fn<SaveAttribute>().mockResolvedValue('Занадто коротко') });
    await user.click(screen.getByRole('button', { name: 'Редагувати назва' }));
    await user.click(screen.getByRole('button', { name: 'Зберегти назва' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Занадто коротко');
    expect(screen.getByRole('textbox', { name: 'Назва' })).toBeInTheDocument();
  });

  it('cancels editing without saving', async () => {
    const { onSave, user } = await renderRow();
    await user.click(screen.getByRole('button', { name: 'Редагувати назва' }));
    await user.click(screen.getByRole('button', { name: 'Скасувати редагування назва' }));

    expect(onSave).not.toHaveBeenCalled();
    expect(screen.queryByRole('textbox')).not.toBeInTheDocument();
  });

  it('edits with a select when options are given', async () => {
    const { onSave, user } = await renderRow({
      options: [
        { value: 'Стара', label: 'Стара' },
        { value: 'Інша', label: 'Інша' },
      ],
    });
    await user.click(screen.getByRole('button', { name: 'Редагувати назва' }));
    await user.click(screen.getByRole('combobox', { name: 'Назва' }));
    await user.click(await screen.findByRole('option', { name: 'Інша' }));
    await user.click(screen.getByRole('button', { name: 'Зберегти назва' }));

    expect(onSave).toHaveBeenCalledWith('Інша');
  });
});
