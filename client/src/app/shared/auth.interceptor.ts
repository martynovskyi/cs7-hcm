import { HttpErrorResponse, type HttpInterceptorFn, type HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

function withToken<T>(req: HttpRequest<T>, accessToken: string): HttpRequest<T> {
  return req.clone({ setHeaders: { Authorization: `Bearer ${accessToken}` } });
}

// Adds the Bearer token to API calls; on 401 refreshes the token pair once and retries,
// logging out when the refresh fails.
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  const accessToken = auth.tokens()?.accessToken;
  if (!accessToken || !req.url.startsWith('/api/') || req.url.startsWith('/api/v1/auth/')) {
    return next(req);
  }

  return next(withToken(req, accessToken)).pipe(
    catchError((err: unknown) => {
      if (!(err instanceof HttpErrorResponse) || err.status !== 401) return throwError(() => err);
      return auth.refresh().pipe(
        switchMap((refreshed) => {
          const tokens = auth.tokens();
          if (!refreshed || !tokens) {
            auth.logout();
            return throwError(() => err);
          }
          return next(withToken(req, tokens.accessToken));
        }),
      );
    }),
  );
};
