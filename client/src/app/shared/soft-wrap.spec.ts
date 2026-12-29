import { Component } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule } from '@angular/forms';
import { render, screen } from '@testing-library/angular';
import userEvent from '@testing-library/user-event';
import { SoftWrap } from './soft-wrap';

@Component({
  imports: [ReactiveFormsModule, SoftWrap],
  template: `
    <form [formGroup]="form" (ngSubmit)="submitted = form.getRawValue().name">
      <textarea appSoftWrap formControlName="name" aria-label="Name"></textarea>
    </form>
  `,
})
class Host {
  readonly form = new FormGroup({ name: new FormControl('') });
  submitted: string | null = null;
}

describe('SoftWrap', () => {
  it('submits the form on Enter instead of adding a line', async () => {
    const { fixture } = await render(Host);
    await userEvent.type(screen.getByRole('textbox', { name: 'Name' }), 'Марія{Enter}');
    expect(fixture.componentInstance.submitted).toBe('Марія');
    expect(screen.getByRole('textbox')).toHaveValue('Марія');
  });

  it('joins pasted lines', async () => {
    const { fixture } = await render(Host);
    await userEvent.click(screen.getByRole('textbox'));
    await userEvent.paste('Петренко \r\nМарія\nОлександрівна');
    expect(fixture.componentInstance.form.value.name).toBe('Петренко Марія Олександрівна');
    expect(screen.getByRole('textbox')).toHaveValue('Петренко Марія Олександрівна');
  });
});
