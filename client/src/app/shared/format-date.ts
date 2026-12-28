export function formatDateTime(value: string): string {
  return new Date(value).toLocaleString('uk-UA');
}

// Formats a date without time (`1990-05-01`). Not through Date, which would shift it by the time zone.
export function formatDate(value: string): string {
  return value.split('-').reverse().join('.');
}

// The day of a Date in the user's time zone, as the API expects it (`1990-05-01`).
export function toIsoDate(date: Date): string {
  const pad = (n: number, length: number) => String(n).padStart(length, '0');
  return `${pad(date.getFullYear(), 4)}-${pad(date.getMonth() + 1, 2)}-${pad(date.getDate(), 2)}`;
}
