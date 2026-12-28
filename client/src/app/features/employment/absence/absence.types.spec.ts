import { calendarDays, daysLabel } from './absence.types';

it.each([
  [0, '0 днів'],
  [1, '1 день'],
  [3, '3 дні'],
  [11, '11 днів'],
  [24, '24 дні'],
])('daysLabel(%i) is «%s»', (days, label) => {
  expect(daysLabel(days)).toBe(label);
});

it.each([
  ['2026-08-01', '2026-08-01', 1],
  ['2026-03-20', '2026-04-02', 14], // across a clock change
  ['2026-08-02', '2026-08-01', null],
  ['', '2026-08-01', null],
])('calendarDays(%s, %s) is %s', (start, end, days) => {
  expect(calendarDays(start, end)).toBe(days);
});
