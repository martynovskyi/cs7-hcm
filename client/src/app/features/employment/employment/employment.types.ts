import type { Department } from '../department/department.types';
import type { Position } from '../position/position.types';

export interface EmploymentPerson {
  id: number;
  surname: string;
  name: string;
  patronymic: string | null;
}

// Worked out by the server from the dates.
export type EmploymentStatus = 'upcoming' | 'current' | 'ended';

export interface EmploymentPosition {
  position: Position;
  department: Department | null; // null when it is not known
  fte: number; // percent of a full-time job, 1-200
}

export interface Employment {
  id: number;
  person: EmploymentPerson;
  positions: EmploymentPosition[]; // at least one; the first is the main one
  start_date: string | null; // yyyy-MM-dd; null when it is not known
  end_date: string | null; // the last day of work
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
  positions: { position_id: number | null; department_id: number | null; fte: number | null }[];
  start_date: string | null;
  end_date: string | null;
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

// Names of the positions with their departments, e.g. to tell employments apart.
export function positionNames({ positions }: Employment): string {
  return positions.map((p) => [p.position.name, p.department?.name].filter(Boolean).join(' — ')).join(', ');
}
