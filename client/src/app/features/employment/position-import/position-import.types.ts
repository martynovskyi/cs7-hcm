import type { Position, SavePositionBody } from '../position/position.types';

export type ImportStatus = 'new' | 'existing' | 'duplicate' | 'invalid';

export interface ImportRow {
  line: number;
  status: ImportStatus;
  name: string;
  error: string | null;
  existing: Position | null;
  duplicate_of: number | null;
}

export interface ImportPreview {
  rows: ImportRow[];
}

export type ConfirmRow = SavePositionBody;

export interface ImportResult {
  created: number;
}
