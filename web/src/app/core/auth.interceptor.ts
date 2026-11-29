import { HttpErrorResponse, HttpInterceptorFn, HttpRequest } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, switchMap, throwError } from 'rxjs';
import { AuthService } from './auth.service';

const PUBLIC = ['/api/v1/auth/login', '/api/v1/auth/register', '/api/v1/auth/refresh'];

function withToken(req: HttpRequest<unknown>, token: string | null) {
  return token ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }) : req;
}

/** Adds the bearer token; on 401 refreshes once and retries, otherwise logs out. */
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const auth = inject(AuthService);
  if (PUBLIC.some(p => req.url.startsWith(p))) return next(req);

  return next(withToken(req, auth.accessToken)).pipe(
    catchError((err: HttpErrorResponse) => {
      if (err.status !== 401 || !auth.loggedIn()) return throwError(() => err);
      try {
        return auth.refresh().pipe(
          switchMap(token => next(withToken(req, token))),
          catchError(e => {
            auth.logout(false);
            return throwError(() => e);
          }),
        );
      } catch {
        auth.logout(false);
        return throwError(() => err);
      }
    }),
  );
};
