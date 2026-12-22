import { HttpErrorResponse } from '@angular/common/http';
import { NETWORK_ERROR, apiErrorMessage } from './api-error';

describe('apiErrorMessage', () => {
  it("prefers the server's { error } message", () => {
    const err = new HttpErrorResponse({ status: 409, error: { error: 'Логін вже зайнятий' } });
    expect(apiErrorMessage(err, 'fallback')).toBe('Логін вже зайнятий');
  });

  it('falls back when the body has no usable message', () => {
    expect(apiErrorMessage(new HttpErrorResponse({ status: 500, error: null }), 'fallback')).toBe('fallback');
    expect(apiErrorMessage(new HttpErrorResponse({ status: 400, error: { error: '' } }), 'fallback')).toBe('fallback');
    expect(apiErrorMessage(new HttpErrorResponse({ status: 400, error: 'text' }), 'fallback')).toBe('fallback');
  });

  it('reports a network error for status 0', () => {
    expect(apiErrorMessage(new HttpErrorResponse({ status: 0 }), 'fallback')).toBe(NETWORK_ERROR);
  });

  it('falls back for non-HTTP errors', () => {
    expect(apiErrorMessage(new Error('boom'), 'fallback')).toBe('fallback');
  });
});
