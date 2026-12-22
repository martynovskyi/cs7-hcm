import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import type { AccountStatus } from '@/features/identity/account/account.types';

export const STATUS_LABELS: Record<AccountStatus, string> = {
  new: 'Новий',
  active: 'Активний',
  disabled: 'Заблокований',
};

@Component({
  selector: 'app-status-chip',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `<span class="chip" [class]="'chip chip-' + status()">{{ label() }}</span>`,
  styles: `
    .chip {
      display: inline-flex;
      align-items: center;
      height: 24px;
      padding: 0 10px;
      border-radius: 12px;
      font: var(--mat-sys-label-medium);
      white-space: nowrap;
      background: var(--mat-sys-surface-container-highest);
      color: var(--mat-sys-on-surface);
    }
    .chip-active { background: var(--app-success); color: #fff; }
    .chip-disabled { background: var(--app-error); color: #fff; }
  `,
})
export class StatusChip {
  readonly status = input.required<AccountStatus>();
  protected readonly label = computed(() => STATUS_LABELS[this.status()]);
}
