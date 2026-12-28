import { groupByLetter, matchesSearch, type RegisterEntry } from './register';

const entry = (name: string, short_name: string | null = null): RegisterEntry => ({ id: 1, name, short_name, status: 'active' });

describe('matchesSearch', () => {
  it.each([
    ['', true],
    [' ОХОРОНИ  здоров\'я ', true],
    ['воз', true],
    ['архів', false],
  ])('looks for «%s» in the name and the short name', (search, expected) => {
    expect(matchesSearch(entry('Відділ охорони здоров’я', 'ВОЗ'), search)).toBe(expected);
  });
});

describe('groupByLetter', () => {
  it('groups by the first letter, ignoring its case, and keeps the order', () => {
    const groups = groupByLetter(['1С-програміст', 'Інженер', 'інспектор', 'Їдальня'].map((name) => entry(name)));
    expect(groups.map((g) => [g.letter, g.entries.map((e) => e.name)])).toEqual([
      ['#', ['1С-програміст']],
      ['І', ['Інженер', 'інспектор']],
      ['Ї', ['Їдальня']],
    ]);
  });
});
