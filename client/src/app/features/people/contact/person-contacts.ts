import { ChangeDetectionStrategy, Component, computed, inject, input, linkedSignal } from '@angular/core';
import { rxResource } from '@angular/core/rxjs-interop';
import { MatButton, MatIconButton } from '@angular/material/button';
import { MatDialog } from '@angular/material/dialog';
import { MatIcon } from '@angular/material/icon';
import { MatProgressSpinner } from '@angular/material/progress-spinner';
import { MatTableModule } from '@angular/material/table';
import { Alert } from '@/shared/alert';
import { AuthService } from '@/shared/auth.service';
import { FORM_DIALOG } from '@/shared/dialog';
import { ContactFormDialog, type ContactFormDialogData } from './contact-form-dialog';
import { contactLink, formatContact } from './contact.format';
import { ContactService } from './contact.service';
import { contactTypeInfo, type Contact } from './contact.types';
import { DeleteContactDialog, type DeleteContactDialogData } from './delete-contact-dialog';

// Contacts of one person and backup contacts of their relatives: two sections of the person page.
@Component({
  selector: 'app-person-contacts',
  imports: [MatTableModule, MatIcon, MatButton, MatIconButton, MatProgressSpinner, Alert],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './person-contacts.html',
  styleUrl: './person-contacts.scss',
})
export class PersonContacts {
  readonly personId = input.required<number>();

  private readonly contacts = inject(ContactService);
  private readonly auth = inject(AuthService);
  private readonly dialog = inject(MatDialog);

  protected readonly canUpdate = computed(() => this.auth.hasPermission('person:update'));

  protected readonly list = rxResource({
    params: () => ({ id: this.personId(), version: this.contacts.changed() }),
    stream: ({ params }) => this.contacts.list(params.id),
  });
  // Stays on the screen while it reloads after a change, but not for another person.
  private readonly data = linkedSignal<{ id: number; loaded: Contact[] | undefined }, Contact[] | undefined>({
    source: () => ({ id: this.personId(), loaded: this.list.hasValue() ? this.list.value() : undefined }),
    computation: ({ id, loaded }, previous) => loaded ?? (previous?.source.id === id ? previous.value : undefined),
  });
  protected readonly sections = computed(() => {
    const all = this.data();
    if (!all) return undefined;
    return [
      {
        id: 'own-contacts-title',
        title: 'Контакти',
        add: 'Додати контакт',
        empty: 'Контактів ще не записано',
        ofRelative: false,
        columns: ['type', 'value', 'note', 'actions'],
        rows: all.filter((c) => c.relative_name === null),
      },
      {
        id: 'relative-contacts-title',
        title: 'Резервні контакти родичів',
        add: 'Додати контакт родича',
        empty: 'Контактів родичів ще не записано',
        ofRelative: true,
        columns: ['relative', 'type', 'value', 'note', 'actions'],
        rows: all.filter((c) => c.relative_name !== null),
      },
    ];
  });

  protected readonly typeInfo = contactTypeInfo;
  protected readonly format = formatContact;
  protected readonly link = contactLink;

  protected edit(ofRelative: boolean, contact?: Contact): void {
    this.dialog.open<ContactFormDialog, ContactFormDialogData>(ContactFormDialog, {
      ...FORM_DIALOG,
      data: { personId: this.personId(), ofRelative, contact },
    });
  }

  protected delete(contact: Contact): void {
    this.dialog.open<DeleteContactDialog, DeleteContactDialogData>(DeleteContactDialog, {
      ...FORM_DIALOG,
      data: { contact },
    });
  }
}
