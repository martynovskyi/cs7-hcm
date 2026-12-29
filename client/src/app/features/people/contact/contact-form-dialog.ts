import { CdkTextareaAutosize } from '@angular/cdk/text-field';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { NonNullableFormBuilder, ReactiveFormsModule } from '@angular/forms';
import { MatButton } from '@angular/material/button';
import { MatCheckbox } from '@angular/material/checkbox';
import { MAT_DIALOG_DATA, MatDialogActions, MatDialogContent, MatDialogRef, MatDialogTitle } from '@angular/material/dialog';
import { MatFormField } from '@angular/material/form-field';
import { MatInput } from '@angular/material/input';
import { MatOption, MatSelect } from '@angular/material/select';
import { Alert } from '@/shared/alert';
import { apiErrorMessage } from '@/shared/api-error';
import { SoftWrap } from '@/shared/soft-wrap';
import { formatContact, normalizeContact, PHONE_PREFIX, withoutUnusedPrefix } from './contact.format';
import { ContactService } from './contact.service';
import { CONTACT_TYPES, contactTypeInfo, type Contact, type ContactType } from './contact.types';

export interface ContactFormDialogData {
  personId: number;
  // A contact of a relative, not of the person.
  ofRelative: boolean;
  // Edit this one; omit to add one.
  contact?: Contact;
}

// Adds or edits a contact of a person or of their relative. Closes with `true` once saved.
@Component({
  selector: 'app-contact-form-dialog',
  imports: [
    ReactiveFormsModule,
    MatDialogTitle,
    MatDialogContent,
    MatDialogActions,
    MatButton,
    MatCheckbox,
    MatFormField,
    MatInput,
    MatSelect,
    MatOption,
    Alert,
    CdkTextareaAutosize,
    SoftWrap,
  ],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './contact-form-dialog.html',
  styles: `
    @media (max-width: 599.98px) {
      .attr-table th, .attr-table td { display: block; width: auto; }
      .attr-table th { padding-bottom: 0; border-bottom: 0; }
    }
  `,
})
export class ContactFormDialog {
  protected readonly data = inject<ContactFormDialogData>(MAT_DIALOG_DATA);
  private readonly contact = this.data.contact;
  protected readonly dialogRef = inject<MatDialogRef<ContactFormDialog, boolean>>(MatDialogRef);
  private readonly contacts = inject(ContactService);

  protected readonly types = CONTACT_TYPES;
  protected readonly title = this.contact
    ? 'Редагувати контакт'
    : this.data.ofRelative
      ? 'Новий контакт родича'
      : 'Новий контакт';
  protected readonly loading = signal(false);
  protected readonly error = signal('');
  protected readonly form = inject(NonNullableFormBuilder).group({
    relativeName: [this.contact?.relative_name ?? ''],
    kinship: [this.contact?.kinship ?? ''],
    type: [this.contact?.type ?? ('phone' as ContactType)],
    value: [this.contact ? formatContact(this.contact.type, this.contact.value) : ''],
    note: [this.contact?.note ?? ''],
    isPrimary: [this.contact?.is_primary ?? false],
  });

  private readonly type = toSignal(this.form.controls.type.valueChanges, { initialValue: this.form.controls.type.value });
  protected readonly typeInfo = computed(() => contactTypeInfo(this.type()));

  // Starts an empty phone with the country code, with the cursor after it.
  protected startValue(input: HTMLTextAreaElement): void {
    const { type, value } = this.form.getRawValue();
    if (type !== 'phone' || value) return;
    this.form.controls.value.setValue(PHONE_PREFIX);
    // A click places the cursor only after the focus event.
    setTimeout(() => {
      if (input.value === PHONE_PREFIX) input.setSelectionRange(PHONE_PREFIX.length, PHONE_PREFIX.length);
    });
  }

  // Shows how the value was understood, e.g. which country a phone was taken for.
  protected formatValue(): void {
    const { type, value } = this.form.getRawValue();
    this.form.controls.value.setValue(formatContact(type, withoutUnusedPrefix(value)));
  }

  protected submit(): void {
    if (this.loading()) return;
    const { relativeName, kinship, type, value, note, isPrimary } = this.form.getRawValue();
    // Without a name the server would take it for the person's own contact.
    if (this.data.ofRelative && !relativeName.trim()) {
      this.error.set("Вкажіть ім'я родича");
      return;
    }
    const normalized = normalizeContact(type, withoutUnusedPrefix(value));
    if (normalized === null) {
      this.error.set(contactTypeInfo(type).error);
      return;
    }
    const body = {
      relative_name: relativeName || null,
      kinship: kinship || null,
      type,
      value: normalized,
      note: note || null,
      is_primary: isPrimary,
    };
    this.error.set('');
    this.setLoading(true);
    (this.contact
      ? this.contacts.update(this.contact.id, body)
      : this.contacts.create(this.data.personId, body)
    ).subscribe({
      next: () => {
        this.setLoading(false);
        this.dialogRef.close(true);
      },
      error: (err: unknown) => {
        this.setLoading(false);
        this.error.set(apiErrorMessage(err, 'Не вдалося зберегти контакт'));
      },
    });
  }

  private setLoading(loading: boolean): void {
    this.loading.set(loading);
    this.dialogRef.disableClose = loading;
  }
}
