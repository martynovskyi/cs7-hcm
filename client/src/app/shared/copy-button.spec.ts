import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { stubClipboard } from '../../test/helpers';
import { CopyButton } from './copy-button';

describe('CopyButton', () => {
  it('copies the value to the clipboard', async () => {
    const user = userEvent.setup();
    const { writeText } = stubClipboard();
    await render(CopyButton, { inputs: { value: 'secret-123', label: 'Копіювати пароль' } });

    await user.click(screen.getByRole('button', { name: 'Копіювати пароль' }));

    expect(writeText).toHaveBeenCalledWith('secret-123');
  });

  it('ignores a denied clipboard', async () => {
    const user = userEvent.setup();
    const { writeText } = stubClipboard();
    writeText.mockRejectedValue(new Error('denied'));
    await render(CopyButton, { inputs: { value: 'x', label: 'Копіювати' } });

    await expect(user.click(screen.getByRole('button', { name: 'Копіювати' }))).resolves.toBeUndefined();
  });
});
