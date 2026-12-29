import { formatDate } from '@/shared/format-date';
import type { Department } from '../department/department.types';
import type { Position } from '../position/position.types';

export interface EmploymentPerson {
  id: number;
  surname: string;
  name: string;
  patronymic: string | null;
}

// Worked out by the server from the dates, for each position and for the whole employment.
export type EmploymentStatus = 'upcoming' | 'current' | 'ended';

export interface EmploymentPosition {
  position: Position;
  department: Department | null; // null when it is not known
  fte: number; // percent of a full-time job, 1-200
  start_date: string | null; // yyyy-MM-dd; null when it is not known
  end_date: string | null; // the last day in the position
  status: EmploymentStatus;
}

export interface Employment {
  id: number;
  person: EmploymentPerson;
  positions: EmploymentPosition[]; // at least one, also former and future ones
  // The first and the last day in any position, worked out by the server.
  start_date: string | null;
  end_date: string | null;
  status: EmploymentStatus;
}

export interface EmploymentsPage {
  data: Employment[];
  total: number;
  page: number;
  limit: number;
}

// Values of the API's `sort` and `status` parameters.
export type EmploymentSortField = 'full_name' | 'position' | 'start_date' | 'end_date';
export type EmploymentFilter = EmploymentStatus | 'all';

// Sent whole on both create and update: null clears a date and the positions replace
// the current ones.
export interface SaveEmploymentBody {
  positions: {
    position_id: number | null;
    department_id: number | null;
    fte: number | null;
    start_date: string | null;
    end_date: string | null;
  }[];
}

export const MAX_POSITIONS = 10;

const STATUS_LABELS: Record<EmploymentStatus, string> = {
  current: 'Працює',
  upcoming: 'Ще не розпочато',
  ended: 'Завершено',
};

export function employmentStatusLabel(status: EmploymentStatus): string {
  return STATUS_LABELS[status];
}

// The positions that say what the person does now; before the start or after the end, the future or former ones.
export function mainPositions({ positions, status }: Employment): EmploymentPosition[] {
  return positions.filter((p) => p.status === status);
}

// Names of the main positions with their departments, e.g. to tell employments apart.
export function positionNames(employment: Employment): string {
  const names = mainPositions(employment).map((p) => [p.position.name, p.department?.name].filter(Boolean).join(' — '));
  return [...new Set(names)].join(', ');
}

// When a position is held; empty when neither date is known.
export function positionPeriod({ start_date, end_date }: EmploymentPosition): string {
  if (start_date && end_date) return `${formatDate(start_date)} – ${formatDate(end_date)}`;
  if (start_date) return `з ${formatDate(start_date)}`;
  return end_date ? `до ${formatDate(end_date)}` : '';
}
