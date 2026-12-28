export type AbsenceType = 'vacation' | 'sick' | 'unpaid' | 'other';

export interface Absence {
  id: number;
  type: AbsenceType;
  start_date: string; // yyyy-MM-dd
  end_date: string; // the last day off
  days: number; // may be fewer than in the period: e.g. public holidays do not count
}

// Vacation days left unused for a period. Entered by hand: absences do not change it.
export interface VacationBalance {
  id: number;
  start_date: string;
  end_date: string;
  days: number;
}

export interface AbsenceOverview {
  balances: VacationBalance[]; // both lists: latest first
  absences: Absence[];
}

export interface SaveAbsenceBody {
  type: AbsenceType;
  start_date: string | null;
  end_date: string | null;
  days: number | null;
}

export type SaveVacationBalanceBody = Omit<SaveAbsenceBody, 'type'>;

export const ABSENCE_TYPES: { value: AbsenceType; label: string }[] = [
  { value: 'vacation', label: 'Відпустка' },
  { value: 'sick', label: 'Лікарняний' },
  { value: 'unpaid', label: 'Без збереження зарплати' },
  { value: 'other', label: 'Інше' },
];

export function absenceTypeLabel(type: AbsenceType): string {
  return ABSENCE_TYPES.find((t) => t.value === type)?.label ?? type;
}

const DAY_FORMS: Partial<Record<Intl.LDMLPluralRule, string>> = { one: 'день', few: 'дні' };
const plural = new Intl.PluralRules('uk');

export function daysLabel(days: number): string {
  return `${days} ${DAY_FORMS[plural.select(days)] ?? 'днів'}`;
}

// Calendar days from the first to the last one, both included; null while the period is not valid.
export function calendarDays(start: string, end: string): number | null {
  const days = (Date.parse(`${end}T00:00:00Z`) - Date.parse(`${start}T00:00:00Z`)) / 86_400_000 + 1;
  return days >= 1 ? days : null;
}
