import { formatDate, formatDateTime } from './format-date';

describe('format-date', () => {
  it('formats a date without shifting it by the time zone', () => {
    expect(formatDate('1990-05-01')).toBe('01.05.1990');
  });

  it('formats a timestamp in the local time zone', () => {
    const value = '2026-01-02T10:00:00Z';
    expect(formatDateTime(value)).toBe(new Date(value).toLocaleString('uk-UA'));
  });
});
