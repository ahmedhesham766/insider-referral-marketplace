import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { I18n, TranslatePipe } from '../../core/i18n/i18n.service';
import { GoogleButtonComponent, GoogleSignIn } from './google-sign-in';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, TranslatePipe, GoogleButtonComponent],
  template: `
    <main class="container narrow">
      <form class="card stack" [formGroup]="form" (ngSubmit)="submit()">
        <h1>{{ 'auth.loginTitle' | t }}</h1>
        @if (error()) { <div class="notice bad">{{ error() }}</div> }
        <label>{{ 'auth.email' | t }} <input type="email" formControlName="email" autocomplete="email" dir="ltr"></label>
        <label>{{ 'auth.password' | t }} <input type="password" formControlName="password" autocomplete="current-password"></label>
        <p class="small" style="margin:-.35rem 0 0;text-align:end"><a routerLink="/forgot-password">{{ 'pw.forgotLink' | t }}</a></p>
        <button type="submit" [disabled]="busy()">{{ 'nav.login' | t }}</button>
        <app-google-button (credential)="google($event)" />
        <p class="muted small">{{ 'auth.noAccount' | t }} <a routerLink="/register">{{ 'nav.register' | t }}</a></p>
      </form>
    </main>`,
})
export class LoginComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  private i18n = inject(I18n);
  busy = signal(false);
  error = signal('');
  form = inject(FormBuilder).nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', Validators.required],
  });

  private googleSignIn = inject(GoogleSignIn);

  google(idToken: string) {
    this.busy.set(true);
    this.error.set('');
    this.googleSignIn.signIn(idToken).subscribe({
      error: e => { if (e?.error?.code !== 'GOOGLE_SIGNUP_REQUIRED') this.error.set(this.i18n.error(e)); this.busy.set(false); },
    });
  }

  submit() {
    if (this.form.invalid) { this.form.markAllAsTouched(); this.error.set(this.i18n.t('common.fixForm')); return; }
    this.busy.set(true);
    this.error.set('');
    const { email, password } = this.form.getRawValue();
    this.auth.login(email, password).subscribe({
      next: t => this.router.navigateByUrl(this.auth.homeFor(t.user)),
      error: e => { this.error.set(this.i18n.error(e)); this.busy.set(false); },
    });
  }
}
