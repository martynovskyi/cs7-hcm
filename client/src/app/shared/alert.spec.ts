import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { Alert } from './alert';

describe('Alert', () => {
  it('renders an error message with role alert', async () => {
    await render(`<app-alert severity="error">Щось пішло не так</app-alert>`, { imports: [Alert] });
    expect(screen.getByRole('alert')).toHaveTextContent('Щось пішло не так');
    expect(screen.queryByRole('button', { name: 'Закрити' })).not.toBeInTheDocument();
  });

  it('renders success as a status and emits closed', async () => {
    const closed = vi.fn();
    await render(`<app-alert severity="success" closable (closed)="closed()">Готово</app-alert>`, {
      imports: [Alert],
      componentProperties: { closed },
    });
    expect(screen.getByRole('status')).toHaveTextContent('Готово');

    await userEvent.click(screen.getByRole('button', { name: 'Закрити' }));
    expect(closed).toHaveBeenCalled();
  });
});
