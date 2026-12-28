import { CdkTextareaAutosize } from '@angular/cdk/text-field';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { PositionService } from './position.service';
import type { Position } from './position.types';

export interface PositionFormDialogData {
  // Rename this position; omit to create a new one.
  position?: Position;
}

// Create-or-rename position dialog. Closes with `true` once saved.
@Component({
  selector: 'app-position-form-dialog',
  imports: [ReactiveFormsModule, MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, MatFormField, MatInput, CdkTextareaAutosize, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>{{ position ? 'Редагувати посаду' : 'Нова посада' }}</h2>
    <form [formGroup]="form" (ngSubmit)="submit()" novalidate>
      <mat-dialog-content>
        @if (error()) {
          <app-alert severity="error" style="margin-bottom: 16px">{{ error() }}</app-alert>
        }
        <mat-form-field class="full-width compact-field">
          <!-- Wraps long names, but the name itself is one line: Enter saves. -->
          <textarea
            matInput
            cdkTextareaAutosize
            cdkAutosizeMinRows="1"
            cdkAutosizeMaxRows="6"
            formControlName="name"
            aria-label="Назва"
            placeholder="Назва"
            autocomplete="off"
            required
            maxlength="255"
            (keydown.enter)="$event.preventDefault(); submit()"
          ></textarea>
        </mat-form-field>
        @if (position) {
          <p class="helper-text">Нову назву буде видно і в уже наявних працевлаштуваннях.</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
        <button mat-flat-button type="submit" [disabled]="loading()">{{ position ? 'Зберегти' : 'Створити' }}</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class PositionFormDialog {
  protected readonly position = inject<PositionFormDialogData>(MAT_DIALOG_DATA).position;
  protected readonly dialogRef = inject<MatDialogRef<PositionFormDialog, boolean>>(MatDialogRef);
  private readonly positions = inject(PositionService);

  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly form = inject(NonNullableFormBuilder).group({ name: [this.position?.name ?? ''] });

  protected submit(): void {
    if (this.loading()) return;
    // Pasted text may have line breaks.
    const body = { name: this.form.getRawValue().name.replace(/\s*[\r\n]+\s*/g, ' ').trim() };
    this.error.set('');
    this.setLoading(true);
    (this.position ? this.positions.update(this.position.id, body) : this.positions.create(body)).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося зберегти посаду'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
