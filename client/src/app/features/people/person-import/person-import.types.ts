import type { Person, SavePersonBody } from '../person/person.types';

export type ImportStatus = 'new' | 'conflict' | 'unchanged' | 'duplicate' | 'invalid';

export interface ImportRow {
  line: number;
  status: ImportStatus;
  surname: string | null;
  name: string | null;
  patronymic: string | null;
  birth_date: string | null; // the original text if it is not a date
  error: string | null;
  matches: Person[];
  duplicate_of: number | null;
}

export interface ImportPreview {
  rows: ImportRow[];
}

export interface ConfirmRow {
  person_id: number | null; // null creates a new person
  person: SavePersonBody;
}

export interface ImportResult {
  created: number;
  updated: number;
}

// What to do with a row: a number updates the person with this id, null is not decided yet.
export type Decision = 'create' | 'skip' | number | null;

const DEFAULT_DECISIONS: Record<ImportStatus, Decision> = {
  new: 'create',
  conflict: null,
  duplicate: null,
  unchanged: 'skip',
  invalid: 'skip',
};

export type Decisions = ReadonlyMap<number, Decision>;

// Decisions are kept by line number.
export function initialDecisions(rows: ImportRow[]): Decisions {
  return new Map(rows.map((row) => [row.line, DEFAULT_DECISIONS[row.status]]));
}

// Settles all undecided rows at once. `update` leaves a row undecided when it is not clear whom to
// update: there are several matches, none, or another row already updates that person.
export function decideRest(rows: ImportRow[], decisions: Decisions, action: 'create' | 'skip' | 'update'): Decisions {
  const next = new Map(decisions);
  const taken = new Set([...decisions.values()].filter((d) => typeof d === 'number'));
  for (const row of rows) {
    if (next.get(row.line) !== null) continue;
    if (action !== 'update') {
      next.set(row.line, action);
      continue;
    }
    const [match, ...others] = row.matches;
    if (!match || others.length > 0 || taken.has(match.id)) continue;
    taken.add(match.id);
    next.set(row.line, match.id);
  }
  return next;
}

export function toConfirmRows(rows: ImportRow[], decisions: Decisions): ConfirmRow[] {
  return rows.flatMap((row) => {
    const decision = decisions.get(row.line);
    if (row.status === 'invalid' || (decision !== 'create' && typeof decision !== 'number')) return [];
    const { surname, name, patronymic, birth_date } = row;
    return [
      {
        person_id: decision === 'create' ? null : decision,
        person: { surname: surname ?? '', name: name ?? '', patronymic, birth_date },
      },
    ];
  });
}
