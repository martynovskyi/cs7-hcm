import { CdkTextareaAutosize } from '@angular/cdk/text-field';
import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { DepartmentService } from './department.service';
import type { Department } from './department.types';

export interface DepartmentFormDialogData {
  // Rename this department; omit to create a new one.
  department?: Department;
}

// Create-or-rename department dialog. Closes with `true` once saved.
@Component({
  selector: 'app-department-form-dialog',
  imports: [ReactiveFormsModule, MatDialogTitle, MatDialogContent, MatDialogActions, MatButton, MatFormField, MatInput, CdkTextareaAutosize, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h2 mat-dialog-title>{{ department ? 'Редагувати підрозділ' : 'Новий підрозділ' }}</h2>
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
        <mat-form-field class="full-width compact-field" style="margin-top: 16px">
          <input matInput formControlName="shortName" aria-label="Скорочення" placeholder="Скорочення (необов'язково)" autocomplete="off" maxlength="50" />
        </mat-form-field>
        @if (department) {
          <p class="helper-text">Нову назву буде видно і в уже наявних працевлаштуваннях.</p>
        }
      </mat-dialog-content>
      <mat-dialog-actions align="end">
        <button mat-button type="button" [disabled]="loading()" (click)="dialogRef.close()">Скасувати</button>
        <button mat-flat-button type="submit" [disabled]="loading()">{{ department ? 'Зберегти' : 'Створити' }}</button>
      </mat-dialog-actions>
    </form>
  `,
})
export class DepartmentFormDialog {
  protected readonly department = inject<DepartmentFormDialogData>(MAT_DIALOG_DATA).department;
  protected readonly dialogRef = inject<MatDialogRef<DepartmentFormDialog, boolean>>(MatDialogRef);
  private readonly departments = inject(DepartmentService);

  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly form = inject(NonNullableFormBuilder).group({
    name: [this.department?.name ?? ''],
    shortName: [this.department?.short_name ?? ''],
  });

  protected submit(): void {
    if (this.loading()) return;
    const { name, shortName } = this.form.getRawValue();
    // Pasted text may have line breaks.
    const body = { name: name.replace(/\s*[\r\n]+\s*/g, ' ').trim(), short_name: shortName.trim() || null };
    this.error.set('');
    this.setLoading(true);
    (this.department ? this.departments.update(this.department.id, body) : this.departments.create(body)).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося зберегти підрозділ'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
