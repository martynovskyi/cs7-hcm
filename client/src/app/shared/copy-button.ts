import { ChangeDetectionStrategy, Component, DestroyRef, inject, input, signal } from '@angular/core';
import { MatIconButton } from '@angular/material/button';
import { MatIcon } from '@angular/material/icon';
import { MatTooltip } from '@angular/material/tooltip';

// Copies `value` to the clipboard; the tooltip briefly confirms the copy.
@Component({
  selector: 'app-copy-button',
  imports: [MatIconButton, MatIcon, MatTooltip],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <button mat-icon-button type="button" [attr.aria-label]="label()" [matTooltip]="copied() ? 'Скопійовано' : label()" (click)="copy()">
      <mat-icon>content_copy</mat-icon>
    </button>
  `,
})
export class CopyButton {
  readonly value = input.required<string>();
  readonly label = input.required<string>();
  protected readonly copied = signal(false);
  private timer: ReturnType<typeof setTimeout> | undefined;

  constructor() {
    inject(DestroyRef).onDestroy(() => clearTimeout(this.timer));
  }

  protected async copy(): Promise<void> {
    try {
      await navigator.clipboard.writeText(this.value());
      this.copied.set(true);
      clearTimeout(this.timer);
      this.timer = setTimeout(() => this.copied.set(false), 1500);
    } catch {
      // clipboard access denied — ignore
    }
  }
}
