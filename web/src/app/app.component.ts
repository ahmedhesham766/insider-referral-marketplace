import { Component, DestroyRef, computed, effect, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { debounceTime, filter, interval, merge, startWith, switchMap } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { Api } from './core/api.service';
import { AuthService } from './core/auth.service';
import { I18n, TranslatePipe } from './core/i18n/i18n.service';
import { ToastsComponent } from './shared/shared';
import { Realtime } from './core/realtime.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [RouterOutlet, RouterLink, RouterLinkActive, TranslatePipe, ToastsComponent],
  styles: [`
    header { background: var(--surface); border-block-end: 1px solid var(--line); position: sticky; top: 0; z-index: 10; }
    .bar { max-width: 1040px; margin-inline: auto; padding: .6rem 1rem; display: flex; align-items: center; gap: 1rem; flex-wrap: wrap; }
    .logo { font-weight: 700; font-size: 1.1rem; color: var(--text); }
    nav { display: flex; gap: .25rem; flex-wrap: wrap; flex: 1; }
    nav a { padding: .35rem .65rem; border-radius: 8px; color: var(--muted); font-weight: 600; }
    nav a.active { background: var(--brand-soft); color: var(--brand); text-decoration: none; }
    .count { background: var(--bad); color: #fff; border-radius: 999px; font-size: .7rem; padding: 0 .4rem; margin-inline-start: .25rem; }
  `],
  template: `
    <header>
      <div class="bar">
        <a class="logo" routerLink="/">{{ 'app.name' | t }}</a>
        @if (auth.role() === 'CANDIDATE' || auth.role() === 'REFERRER') {
          <span class="badge" data-tone="muted">{{ 'mode.' + auth.role() | t }}</span>
        }
        <nav>
          @switch (auth.role()) {
            @case ('CANDIDATE') {
              <a routerLink="/opportunities" routerLinkActive="active">{{ 'nav.opportunities' | t }}</a>
              <a routerLink="/candidate/requests" routerLinkActive="active">{{ 'nav.myRequests' | t }}</a>
              <a routerLink="/candidate/profile" routerLinkActive="active">{{ 'nav.profile' | t }}</a>
            }
            @case ('REFERRER') {
              <a routerLink="/referrer/requests" routerLinkActive="active">{{ 'nav.incoming' | t }}</a>
              <a routerLink="/referrer/offers" routerLinkActive="active">{{ 'nav.myOffers' | t }}</a>
              <a routerLink="/referrer/post" routerLinkActive="active">{{ 'nav.post' | t }}</a>
              <a routerLink="/opportunities" routerLinkActive="active">{{ 'nav.opportunities' | t }}</a>
              <a routerLink="/referrer/commissions" routerLinkActive="active">{{ 'nav.commissions' | t }}</a>
              <a routerLink="/referrer/profile" routerLinkActive="active">{{ 'nav.profile' | t }}</a>
            }
            @case ('ADMIN') {
              <a routerLink="/admin/stats" routerLinkActive="active">{{ 'nav.adminStats' | t }}</a>
              <a routerLink="/admin/verifications" routerLinkActive="active">{{ 'nav.adminVerifications' | t }}</a>
              <a routerLink="/admin/reports" routerLinkActive="active">{{ 'nav.adminReports' | t }}</a>
              <a routerLink="/admin/payments" routerLinkActive="active">{{ 'nav.adminPayments' | t }}</a>
              <a routerLink="/admin/users" routerLinkActive="active">{{ 'nav.adminUsers' | t }}</a>
              <a routerLink="/admin/settings" routerLinkActive="active">{{ 'nav.adminSettings' | t }}</a>
            }
            @default {
              <a routerLink="/opportunities" routerLinkActive="active">{{ 'nav.opportunities' | t }}</a>
            }
          }
        </nav>
        <div class="row">
          @if (auth.loggedIn()) {
            @if (auth.role() !== 'ADMIN') {
              <a routerLink="/chats" routerLinkActive="active">
                {{ 'nav.chats' | t }}@if (chatUnread() > 0) {<span class="count">{{ chatUnread() }}</span>}
              </a>
              <a routerLink="/notifications" routerLinkActive="active">
                {{ 'nav.notifications' | t }}@if (unread() > 0) {<span class="count">{{ unread() }}</span>}
              </a>
            }
            @if (auth.role() === 'CANDIDATE' || auth.role() === 'REFERRER') {
              <button class="secondary mode" (click)="switchMode()" [title]="'mode.' + auth.role() | t">
                {{ modeLabel() | t }}</button>
            }
            <button class="secondary" (click)="auth.logout()">{{ 'nav.logout' | t }}</button>
          } @else {
            <a routerLink="/login">{{ 'nav.login' | t }}</a>
            <a class="btn" routerLink="/register">{{ 'nav.register' | t }}</a>
          }
          <button class="secondary" (click)="i18n.toggle()">{{ 'lang.switch' | t }}</button>
        </div>
      </div>
    </header>
    <router-outlet />
    <app-toasts />
  `,
})
export class AppComponent {
  auth = inject(AuthService);
  i18n = inject(I18n);
  private api = inject(Api);
  private router = inject(Router);
  private realtime = inject(Realtime);
  private destroyRef = inject(DestroyRef);
  unread = signal(0);
  /** Unread chat messages on the side the user acts as. */
  chatUnread = signal(0);

  /** The other role: switch to it, or offer to add it. */
  private otherRole = computed(() => (this.auth.role() === 'CANDIDATE' ? 'REFERRER' : 'CANDIDATE') as 'CANDIDATE' | 'REFERRER');
  modeLabel = computed(() => {
    const other = this.otherRole();
    const has = this.auth.holds(other);
    return other === 'REFERRER' ? (has ? 'mode.toReferrer' : 'mode.becomeReferrer') : (has ? 'mode.toCandidate' : 'mode.becomeCandidate');
  });

  switchMode() {
    const other = this.otherRole();
    if (!this.auth.holds(other)) {
      this.router.navigate(['/add-role'], { queryParams: { to: other } });
      return;
    }
    this.auth.switchRole(other).subscribe({ next: () => this.router.navigateByUrl(this.auth.homeFor()), error: () => {} });
  }

  constructor() {
    // Unread badges: re-counted on navigation, on anything live (chat notifications are grouped, so we
    // can't just add one) and every 30 seconds.
    const refresh$ = merge(interval(30_000), this.router.events.pipe(filter(e => e instanceof NavigationEnd)),
      this.realtime.notifications$, this.realtime.chat$, this.realtime.readLocally$, this.realtime.reconnected$).pipe(
      startWith(0),
      debounceTime(300),
      filter(() => this.auth.loggedIn() && this.auth.user()?.role !== 'ADMIN'),
      takeUntilDestroyed(this.destroyRef),
    );
    refresh$.pipe(switchMap(() => this.api.unreadCount())).subscribe({ next: r => this.unread.set(r.count), error: () => {} });
    refresh$.pipe(switchMap(() => this.api.chatUnread())).subscribe({ next: r => this.chatUnread.set(r.count), error: () => {} });
    effect(() => { if (!this.auth.loggedIn()) { this.unread.set(0); this.chatUnread.set(0); } });
  }
}
