import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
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

/** Role check + phone verification (required for every business action, spec 3.1). */
export function roleGuard(role: Role): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    const me = auth.user();
    if (!me) return router.parseUrl('/login');
    if (me.role !== role) return router.parseUrl(auth.homeFor(me));
    if (role !== 'ADMIN' && !me.phoneVerified) return router.parseUrl('/verify-phone');
    return true;
  };
}
