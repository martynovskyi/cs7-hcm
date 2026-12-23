export interface Person {
  id: number;
  surname: string;
  name: string;
  patronymic: string | null;
  birth_date: string | null; // yyyy-MM-dd
}

export interface PersonDetailData extends Person {
  created_at: string;
  created_by: number;
  updated_at: string;
  updated_by: number;
}

export interface PeoplePage {
  data: Person[];
  total: number;
  page: number;
  limit: number;
}

// Values of the API's `sort` parameter.
export type PersonSortField = 'full_name' | 'birth_date';

// Sent whole on both create and update: null clears the field.
export type SavePersonBody = Omit<Person, 'id'>;

export function fullName({ surname, name, patronymic }: Pick<Person, 'surname' | 'name' | 'patronymic'>): string {
  return [surname, name, patronymic].filter(Boolean).join(' ');
}
