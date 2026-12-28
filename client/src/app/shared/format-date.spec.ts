import { formatDate, formatDateTime, toIsoDate } from './format-date';

describe('format-date', () => {
  it('formats a date without shifting it by the time zone', () => {
    expect(formatDate('1990-05-01')).toBe('01.05.1990');
  });

  it('turns a local day into the API format', () => {
    expect(toIsoDate(new Date(1990, 4, 1))).toBe('1990-05-01');
    expect(toIsoDate(new Date(1990, 4, 1, 23, 59))).toBe('1990-05-01');
  });

  it('formats a timestamp in the local time zone', () => {
    const value = '2026-01-02T10:00:00Z';
    expect(formatDateTime(value)).toBe(new Date(value).toLocaleString('uk-UA'));
  });
});
