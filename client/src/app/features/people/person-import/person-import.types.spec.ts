import { decideRest, initialDecisions, toConfirmRows, type ImportRow } from './person-import.types';

const person = (id: number) => ({ id, surname: 'Петренко', name: 'Іван', patronymic: null, birth_date: null });

function row(line: number, status: ImportRow['status'], matchIds: number[] = []): ImportRow {
  return {
    line,
    status,
    surname: 'Петренко',
    name: 'Іван',
    patronymic: null,
    birth_date: null,
    error: null,
    matches: matchIds.map(person),
    duplicate_of: null,
  };
}

const rows = [
  row(2, 'new'),
  row(3, 'conflict', [5]),
  row(4, 'conflict', [5]),
  row(5, 'conflict', [6, 7]),
  row(6, 'duplicate'),
  row(7, 'unchanged', [8]),
  row(8, 'invalid'),
];

describe('import decisions', () => {
  it('leaves only conflicts and duplicates to the user', () => {
    expect([...initialDecisions(rows)]).toEqual([
      [2, 'create'],
      [3, null],
      [4, null],
      [5, null],
      [6, null],
      [7, 'skip'],
      [8, 'skip'],
    ]);
  });

  it('settles the undecided rows without touching the others', () => {
    expect([...decideRest(rows, initialDecisions(rows), 'skip').values()]).toEqual([
      'create', 'skip', 'skip', 'skip', 'skip', 'skip', 'skip',
    ]);
    expect([...decideRest(rows, initialDecisions(rows), 'create').values()]).toEqual([
      'create', 'create', 'create', 'create', 'create', 'skip', 'skip',
    ]);
  });

  it('updates only where it is clear whom, and nobody twice', () => {
    const decided = decideRest(rows, initialDecisions(rows), 'update');
    expect([...decided.values()]).toEqual(['create', 5, null, null, null, 'skip', 'skip']);
  });

  it('sends only created and updated rows, never invalid ones', () => {
    const decisions = new Map([...decideRest(rows, initialDecisions(rows), 'update'), [8, 'create' as const]]);
    expect(toConfirmRows(rows, decisions)).toEqual([
      { person_id: null, person: { surname: 'Петренко', name: 'Іван', patronymic: null, birth_date: null } },
      { person_id: 5, person: { surname: 'Петренко', name: 'Іван', patronymic: null, birth_date: null } },
    ]);
  });
});
