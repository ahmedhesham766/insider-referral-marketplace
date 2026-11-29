import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, finalize, map, shareReplay, tap } from 'rxjs';
import { Api } from './api.service';
import { Me, RegisterRequest, Role, TokenResponse } from './api.models';

const ACCESS = 'ir.access';
const REFRESH = 'ir.refresh';
const USER = 'ir.user';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private api = inject(Api);
  private router = inject(Router);

  readonly user = signal<Me | null>(readUser());
  readonly loggedIn = computed(() => this.user() !== null);
  readonly role = computed<Role | null>(() => this.user()?.role ?? null);

  private refreshing$: Observable<string> | null = null;

  get accessToken(): string | null { return localStorage.getItem(ACCESS); }

  login(email: string, password: string) { return this.api.login(email, password).pipe(tap(t => this.store(t))); }
  register(body: RegisterRequest) { return this.api.register(body).pipe(tap(t => this.store(t))); }

  setUser(me: Me) {
    this.user.set(me);
    localStorage.setItem(USER, JSON.stringify(me));
  }

  /** Single in-flight refresh shared by all requests that hit a 401. */
  refresh(): Observable<string> {
    const token = localStorage.getItem(REFRESH);
    if (!token) throw new Error('no refresh token');
    this.refreshing$ ??= this.api.refresh(token).pipe(
      tap(t => this.store(t)),
      map(t => t.accessToken),
      finalize(() => (this.refreshing$ = null)),
      shareReplay(1),
    );
    return this.refreshing$;
  }

  logout(callServer = true) {
    if (callServer && this.accessToken) this.api.logout().subscribe({ error: () => {} });
    localStorage.removeItem(ACCESS);
    localStorage.removeItem(REFRESH);
    localStorage.removeItem(USER);
    this.user.set(null);
    this.router.navigateByUrl('/login');
  }

  /** Where a user lands after login, given what they still need to do. */
  homeFor(me: Me | null = this.user()): string {
    if (!me) return '/login';
    if (me.role === 'ADMIN') return '/admin/stats';
    if (!me.phoneVerified) return '/verify-phone';
    return me.role === 'CANDIDATE' ? '/opportunities' : '/referrer/requests';
  }

  private store(t: TokenResponse) {
    localStorage.setItem(ACCESS, t.accessToken);
    localStorage.setItem(REFRESH, t.refreshToken);
    this.setUser(t.user);
  }
}

function readUser(): Me | null {
  try {
    const raw = localStorage.getItem(USER);
    return raw ? (JSON.parse(raw) as Me) : null;
  } catch {
    return null;
  }
}
