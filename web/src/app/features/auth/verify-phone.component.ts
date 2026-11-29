import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { Api } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { I18n, TranslatePipe } from '../../core/i18n/i18n.service';
import { Toast } from '../../shared/shared';

@Component({
  selector: 'app-verify-phone',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  template: `
    <main class="container narrow">
      <div class="card stack">
        <h1>{{ 'auth.phoneTitle' | t }}</h1>
        <p class="muted">{{ 'auth.phoneText' | t: { phone: '' } }} <bdi dir="ltr">{{ auth.user()?.phone }}</bdi></p>
        @if (error()) { <div class="notice bad">{{ error() }}</div> }
        <button class="secondary" (click)="send()" [disabled]="busy()">
          {{ (sent() ? 'auth.resendCode' : 'auth.sendCode') | t }}
        </button>
        @if (sent()) {
          <form class="stack" (ngSubmit)="verify()">
            <label>{{ 'auth.code' | t }}
              <input class="mono" name="code" [(ngModel)]="code" inputmode="numeric" maxlength="6" pattern="\\d{6}" dir="ltr" autocomplete="one-time-code">
            </label>
            <button type="submit" [disabled]="code.length !== 6 || busy()">{{ 'auth.verify' | t }}</button>
          </form>
        }
      </div>
    </main>`,
})
export class VerifyPhoneComponent {
  auth = inject(AuthService);
  private api = inject(Api);
  private router = inject(Router);
  private i18n = inject(I18n);
  private toast = inject(Toast);
  sent = signal(false);
  busy = signal(false);
  error = signal('');
  code = '';

  send() {
    this.busy.set(true);
    this.error.set('');
    this.api.sendPhoneOtp().subscribe({
      next: () => { this.sent.set(true); this.busy.set(false); this.toast.ok(this.i18n.t('auth.codeSent')); },
      error: e => { this.error.set(this.i18n.error(e)); this.busy.set(false); },
    });
  }

  verify() {
    this.busy.set(true);
    this.error.set('');
    this.api.verifyPhone(this.code).subscribe({
      next: me => {
        this.auth.setUser(me);
        this.router.navigateByUrl(me.role === 'REFERRER' ? '/referrer/verification' : '/candidate/profile');
      },
      error: e => { this.error.set(this.i18n.error(e)); this.busy.set(false); },
    });
  }
}
