import { HttpErrorResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';
import { Api } from './api.service';
import { Role } from './api.models';
import { AuthService } from './auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.loggedIn() ? true : inject(Router).parseUrl('/login');
};

export const guestGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return auth.loggedIn() ? inject(Router).parseUrl(auth.homeFor()) : true;
};

/**
 * Role check. A user who holds both roles is switched to the one the page needs (e.g. a notification
 * link to a referrer page while acting as a candidate).
 */
export function roleGuard(role: Role): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const me = auth.user();
    if (!me) return router.parseUrl('/login');
    if (me.role === role) return true;
    if (role !== 'ADMIN' && auth.holds(role, me)) {
      return auth.switchRole(role).pipe(map(() => true), catchError(() => of(router.parseUrl(auth.homeFor()))));
    }
    return router.parseUrl(auth.homeFor(me));
  };
}

/** A request is either one the user made or one they received: act as that side before the page opens. */
export const requestSideGuard: CanActivateFn = route => {
  const auth = inject(AuthService);
  const api = inject(Api);
  const me = auth.user();
  const other: Role | null = me?.role === 'CANDIDATE' ? 'REFERRER' : me?.role === 'REFERRER' ? 'CANDIDATE' : null;
  if (!me || !other || !auth.holds(other, me)) return true;
  return api.request(Number(route.paramMap.get('id'))).pipe(
    map(() => true),
    catchError((e: HttpErrorResponse) => e.status === 403 || e.status === 404
      ? auth.switchRole(other).pipe(map(() => true), catchError(() => of(true)))
      : of(true)),
  );
};
