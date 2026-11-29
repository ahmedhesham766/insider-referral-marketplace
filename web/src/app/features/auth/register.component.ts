import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { I18n, TranslatePipe } from '../../core/i18n/i18n.service';

@Component({
  selector: 'app-register',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink, TranslatePipe],
  template: `
    <main class="container narrow">
      <form class="card stack" [formGroup]="form" (ngSubmit)="submit()">
        <h1>{{ 'auth.registerTitle' | t }}</h1>
        @if (error()) { <div class="notice bad">{{ error() }}</div> }

        <fieldset class="stack" style="border:0;padding:0;margin:0">
          <legend style="font-weight:600;margin-bottom:.3rem">{{ 'auth.iAm' | t }}</legend>
          <label class="inline"><input type="radio" formControlName="role" value="CANDIDATE"> {{ 'auth.roleCandidate' | t }}</label>
          <label class="inline"><input type="radio" formControlName="role" value="REFERRER"> {{ 'auth.roleReferrer' | t }}</label>
        </fieldset>

        <label>{{ 'auth.fullName' | t }} <input formControlName="fullName" autocomplete="name"></label>
        <label>{{ 'auth.email' | t }} <input type="email" formControlName="email" autocomplete="email" dir="ltr"></label>
        <label>{{ 'auth.password' | t }} <input type="password" formControlName="password" autocomplete="new-password" minlength="8"></label>
        <label>{{ 'auth.phone' | t }} <input type="tel" formControlName="phone" placeholder="01xxxxxxxxx" dir="ltr" autocomplete="tel"></label>
        <label>{{ 'auth.linkedin' | t }}
          <input type="url" formControlName="linkedinUrl" placeholder="https://www.linkedin.com/in/your-name" dir="ltr">
        </label>
        <button type="submit" [disabled]="form.invalid || busy()">{{ 'nav.register' | t }}</button>
        <p class="muted small">{{ 'auth.haveAccount' | t }} <a routerLink="/login">{{ 'nav.login' | t }}</a></p>
      </form>
    </main>`,
})
export class RegisterComponent {
  private auth = inject(AuthService);
  private router = inject(Router);
  private i18n = inject(I18n);
  busy = signal(false);
  error = signal('');
  form = inject(FormBuilder).nonNullable.group({
    role: [(inject(ActivatedRoute).snapshot.queryParamMap.get('role') === 'REFERRER' ? 'REFERRER' : 'CANDIDATE') as 'CANDIDATE' | 'REFERRER'],
    fullName: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    phone: ['', Validators.required],
    linkedinUrl: ['', Validators.required],
  });

  submit() {
    this.busy.set(true);
    this.error.set('');
    this.auth.register({ ...this.form.getRawValue(), locale: this.i18n.lang() }).subscribe({
      next: () => this.router.navigateByUrl('/verify-phone'),
      error: e => { this.error.set(this.i18n.error(e)); this.busy.set(false); },
    });
  }
}
