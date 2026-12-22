import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-home',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<h1>Ласкаво просимо до системи документообігу</h1>`,
  styles: `
    :host {
      display: flex;
      flex: 1;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      padding: 48px;
    }
    h1 {
      margin: 0;
      font: var(--mat-sys-headline-large);
      font-weight: 600;
      letter-spacing: -0.5px;
      text-align: center;
    }
    @media (max-width: 899.98px) {
      :host { padding: 16px; }
    }
  `,
})
export class Home {}
