export function formatDateTime(value: string): string {
  return new Date(value).toLocaleString('uk-UA');
}

// Formats a date without time (`1990-05-01`). Not through Date, which would shift it by the time zone.
export function formatDate(value: string): string {
  return value.split('-').reverse().join('.');
}
