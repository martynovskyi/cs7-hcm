import { HttpErrorResponse } from '@angular/common/http';

export const NETWORK_ERROR = 'Помилка мережі — чи запущений сервер?';

// Turns a failed HttpClient call into a user-facing message, preferring the server's
// `{ error }` message (already localized) over the given fallback.
export function apiErrorMessage(err: unknown, fallback: string): string {
  if (err instanceof HttpErrorResponse) {
    if (err.status === 0) return NETWORK_ERROR;
    const body: unknown = err.error;
    if (body && typeof body === 'object' && 'error' in body && typeof body.error === 'string' && body.error) {
      return body.error;
    }
  }
  return fallback;
}
