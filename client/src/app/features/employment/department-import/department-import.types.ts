import type { Department, SaveDepartmentBody } from '../department/department.types';

export type ImportStatus = 'new' | 'existing' | 'duplicate' | 'invalid';

export interface ImportRow {
  line: number;
  status: ImportStatus;
  name: string;
  short_name: string | null;
  error: string | null;
  existing: Department | null;
  duplicate_of: number | null;
}

export interface ImportPreview {
  rows: ImportRow[];
}

export type ConfirmRow = SaveDepartmentBody;

export interface ImportResult {
  created: number;
}
