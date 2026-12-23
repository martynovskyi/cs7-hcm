import { ChangeDetectionStrategy, Component } from '@angular/core';
import { OfficeCat } from './office-cat';

@Component({
  selector: 'app-home',
  imports: [OfficeCat],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<h1>Головна</h1><app-office-cat />`,
  styles: `
    :host {
      display: flex;
      flex: 1;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      gap: 24px;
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
