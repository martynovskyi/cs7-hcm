import { ChangeDetectionStrategy, Component, booleanAttribute, computed, input, output } from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';

export type AlertSeverity = 'error' | 'success';

// Inline status message (Angular Material has no alert component). Put action buttons in
// an element marked `alertAction`; set `closable` to show a close button that emits `closed`.
@Component({
  selector: 'app-alert',
  imports: [MatIcon, MatIconButton],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="alert" [class]="'alert alert-' + severity()" [attr.role]="severity() === 'error' ? 'alert' : 'status'">
      <mat-icon class="alert-icon">{{ icon() }}</mat-icon>
      <div class="alert-message"><ng-content /></div>
      <div class="alert-actions">
        <ng-content select="[alertAction]" />
        @if (closable()) {
          <button mat-icon-button type="button" aria-label="Закрити" (click)="closed.emit()">
            <mat-icon>close</mat-icon>
          </button>
        }
      </div>
    </div>
  `,
  styles: `
    :host { display: block; }
    .alert {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 4px 8px 4px 16px;
      min-height: 44px;
      border-radius: 8px;
      font: var(--mat-sys-body-medium);
    }
    .alert-error { background: var(--app-error-bg); color: var(--app-error); }
    .alert-success { background: var(--app-success-bg); color: var(--app-success); }
    .alert-message { flex: 1; color: var(--mat-sys-on-surface); padding: 8px 0; }
    .alert-actions { display: flex; align-items: center; gap: 4px; }
  `,
})
export class Alert {
  readonly severity = input<AlertSeverity>('error');
  readonly closable = input(false, { transform: booleanAttribute });
  readonly closed = output<void>();

  protected readonly icon = computed(() => (this.severity() === 'error' ? 'error' : 'check_circle'));
}
