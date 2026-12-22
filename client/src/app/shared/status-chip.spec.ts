import { render, screen } from '@testing-library/angular';
import { StatusChip } from './status-chip';

describe('StatusChip', () => {
  it.each([
    ['new', 'Новий'],
    ['active', 'Активний'],
    ['disabled', 'Заблокований'],
  ] as const)('labels %s as %s', async (status, label) => {
    await render(StatusChip, { inputs: { status } });
    expect(screen.getByText(label)).toBeInTheDocument();
  });
});
