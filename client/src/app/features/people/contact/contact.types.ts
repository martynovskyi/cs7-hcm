export type ContactType = 'phone' | 'email' | 'messenger' | 'other';

export interface Contact {
  id: number;
  relative_name: string | null; // whose contact it is; null when it is the person's own
  kinship: string | null; // who the relative is to the person
  type: ContactType;
  value: string;
  note: string | null;
  is_primary: boolean; // one of each type among own contacts, and one among those of relatives
}

// Sent whole on both create and update: null clears the field.
export type SaveContactBody = Omit<Contact, 'id'>;

export interface ContactTypeInfo {
  value: ContactType;
  label: string;
  placeholder: string;
  hint: string;
  error: string; // when the value does not fit the type
  inputMode: 'tel' | 'email' | 'text'; // keyboard on phones
}

export const CONTACT_TYPES: ContactTypeInfo[] = [
  {
    value: 'phone',
    label: 'Телефон',
    placeholder: '+380 44 000 00 00',
    hint: 'Для іноземного або короткого внутрішнього номера зітріть +380.',
    error: 'Некоректний номер телефону. Приклад: +380 44 000 00 00',
    inputMode: 'tel',
  },
  {
    value: 'email',
    label: 'Електронна пошта',
    placeholder: 'name@example.com',
    hint: '',
    error: 'Некоректна електронна пошта. Приклад: name@example.com',
    inputMode: 'email',
  },
  {
    value: 'messenger',
    label: 'Месенджер',
    placeholder: '@username',
    hint: 'Ім\'я користувача, номер телефону або посилання. Назву месенджера вкажіть у примітці.',
    error: "Вкажіть ім'я користувача, номер телефону або посилання",
    inputMode: 'text',
  },
  {
    value: 'other',
    label: 'Інше',
    placeholder: '',
    hint: '',
    error: 'Контакт має містити від 1 до 255 символів',
    inputMode: 'text',
  },
];

export function contactTypeInfo(type: ContactType): ContactTypeInfo {
  return CONTACT_TYPES.find((t) => t.value === type) ?? CONTACT_TYPES[CONTACT_TYPES.length - 1];
}
