import { ChangeDetectionStrategy, Component, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { MatIconButton } from '@angular/material/button';
import { MatFormField, MatHint } from '@angular/material/form-field';
import { MatIcon } from '@angular/material/icon';
import { MatInput } from '@angular/material/input';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatOption, MatSelect } from '@angular/material/select';

export interface SelectOption {
  value: string;
  label: string;
}

// Resolves to an error message to show, or null when the save succeeded.
export type SaveAttribute = (value: string) => Promise<string | null>;

// A "label | value | edit" table row that switches to an inline input (or select, given `options`).
// Use on a <tr>: <tr app-editable-attribute-row label="…" [value]="…" [onSave]="…"></tr>.
// Content projected into the row replaces the plain `value` in read mode.
@Component({
  selector: 'tr[app-editable-attribute-row]',
  imports: [FormsModule, MatFormField, MatHint, MatInput, MatSelect, MatOption, MatIconButton, MatIcon, MatProgressSpinner],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './editable-attribute-row.html',
  styles: `
    .actions { width: 1%; white-space: nowrap; text-align: right; }
    .mat-mdc-form-field { width: 100%; }
    .error-hint { color: var(--mat-sys-error); }
  `,
})
export class EditableAttributeRow {
  readonly label = input.required<string>();
  readonly value = input.required<string>();
  readonly editable = input(false);
  readonly disabled = input(false);
  readonly multiline = input(false);
  readonly options = input<SelectOption[]>();
  readonly minLength = input<number>();
  readonly maxLength = input<number>();
  // Shown under the input while editing, unless a save error takes its place.
  readonly hint = input<string>();
  readonly onSave = input.required<SaveAttribute>();

  protected readonly editing = signal(false);
  protected readonly draft = signal('');
  protected readonly saving = signal(false);
  protected readonly error = signal('');

  protected startEdit(): void {
    this.draft.set(this.value());
    this.error.set('');
    this.editing.set(true);
  }

  protected cancelEdit(): void {
    this.editing.set(false);
    this.error.set('');
  }

  protected async save(): Promise<void> {
    this.saving.set(true);
    this.error.set('');
    const errorMessage = await this.onSave()(this.draft());
    this.saving.set(false);
    if (errorMessage) {
      this.error.set(errorMessage);
      return;
    }
    this.editing.set(false);
  }
}
