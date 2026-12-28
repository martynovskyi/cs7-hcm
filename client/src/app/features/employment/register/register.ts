export interface RegisterEntry {
  id: number;
  name: string;
  short_name?: string | null; // abbreviation
  status: 'active' | 'inactive';
}

export interface LetterGroup<T> {
  letter: string;
  entries: T[];
}

// Ignores case, extra spaces and the kind of apostrophe, like the server does when comparing names.
function comparable(text: string): string {
  return text.trim().replace(/\s+/g, ' ').replace(/[’ʼ‘`´]/g, "'").toLocaleLowerCase('uk');
}

export function matchesSearch(entry: RegisterEntry, search: string): boolean {
  const wanted = comparable(search);
  return [entry.name, entry.short_name ?? ''].some((text) => comparable(text).includes(wanted));
}

// Keeps the given order. Names that do not start with a letter share the group «#».
export function groupByLetter<T extends RegisterEntry>(entries: T[]): LetterGroup<T>[] {
  const groups = new Map<string, T[]>();
  for (const entry of entries) {
    const first = entry.name.charAt(0).toLocaleUpperCase('uk');
    const letter = /\p{L}/u.test(first) ? first : '#';
    groups.set(letter, [...(groups.get(letter) ?? []), entry]);
  }
  return [...groups].map(([letter, group]) => ({ letter, entries: group }));
}
