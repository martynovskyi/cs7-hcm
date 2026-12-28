import { Component } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { render, screen, waitFor } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { DateField } from './date-field';

@Component({
  imports: [ReactiveFormsModule, DateField],
  template: `<form [formGroup]="form"><app-date-field formControlName="day" label="Дата" /></form>`,
})
class Host {
  readonly form = new FormGroup({ day: new FormControl('2026-12-28', { nonNullable: true }) });
}

async function renderField() {
  const { fixture } = await render(Host);
  return { user: userEvent.setup(), day: fixture.componentInstance.form.controls.day, input: screen.getByLabelText('Дата') };
}

describe('DateField', () => {
  it('shows the date the Ukrainian way', async () => {
    const { input, day } = await renderField();
    expect(input).toHaveValue('28.12.2026');
    day.setValue('');
    expect(input).toHaveValue('');
  });

  it.each(['01.05.1990', '1.5.1990', '1/5/1990', '01051990', ' 01.05.1990 '])('reads the typed date %s', async (text) => {
    const { user, input, day } = await renderField();
    await user.clear(input);
    await user.type(input, text);
    await user.tab();
    expect(day.value).toBe('1990-05-01');
    expect(day.valid).toBe(true);
    expect(input).toHaveValue('01.05.1990');
  });

  it.each(['31.02.2026', '12.2026', '05/31/2026', '01.05.26', 'завтра'])('rejects %s', async (text) => {
    const { user, input, day } = await renderField();
    await user.clear(input);
    await user.type(input, text);
    expect(day.value).toBe('');
    expect(day.hasError('date')).toBe(true);

    await user.clear(input);
    expect(day.valid).toBe(true);
  });

  it('takes the date chosen in the calendar', async () => {
    const { user, input, day } = await renderField();
    await user.click(screen.getByRole('button', { name: 'Відкрити календар: Дата' }));
    expect(await screen.findByRole('button', { name: 'Наступний місяць' })).toBeInTheDocument();
    expect(screen.getAllByRole('columnheader')[0]).toHaveTextContent(/пн/i);
    await user.click(screen.getByRole('button', { name: /^15 грудня 2026/ }));

    expect(day.value).toBe('2026-12-15');
    expect(input).toHaveValue('15.12.2026');
  });

  it('has a single icon', async () => {
    await renderField();
    const button = screen.getByRole('button', { name: 'Відкрити календар: Дата' });
    expect(button.querySelectorAll('mat-icon, svg')).toHaveLength(1);
  });

  it('can be disabled', async () => {
    const { input, day } = await renderField();
    day.disable();
    await waitFor(() => expect(input).toBeDisabled());
    expect(screen.getByRole('button', { name: 'Відкрити календар: Дата' })).toBeDisabled();
  });
});
