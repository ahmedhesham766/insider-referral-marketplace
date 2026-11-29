import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe } from '../../core/i18n/i18n.service';

@Component({
  selector: 'app-landing',
  standalone: true,
  imports: [RouterLink, TranslatePipe],
  styles: [`
    .hero { padding: 3rem 0 2rem; }
    .hero h1 { font-size: 2.2rem; max-width: 720px; }
    .hero p { font-size: 1.1rem; max-width: 640px; }
    ol { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 1rem; padding: 0; list-style: none; counter-reset: s; }
    ol li { counter-increment: s; }
    ol li::before { content: counter(s); display: inline-grid; place-items: center; width: 1.8rem; height: 1.8rem;
      border-radius: 50%; background: var(--brand); color: #fff; font-weight: 700; margin-inline-end: .5rem; }
  `],
  template: `
    <main class="container">
      <section class="hero stack">
        <h1>{{ 'app.slogan' | t }}</h1>
        <p class="muted">{{ 'app.sloganSub' | t }}</p>
        <div class="row">
          <a class="btn" routerLink="/opportunities">{{ 'landing.cta' | t }}</a>
          <a class="btn secondary" routerLink="/register" [queryParams]="{ role: 'REFERRER' }">{{ 'landing.ctaReferrer' | t }}</a>
        </div>
      </section>
      <ol>
        <li class="card">{{ 'landing.step1' | t }}</li>
        <li class="card">{{ 'landing.step2' | t }}</li>
        <li class="card">{{ 'landing.step3' | t }}</li>
        <li class="card">{{ 'landing.step4' | t }}</li>
      </ol>
      <div class="grid" style="margin-top:1.5rem">
        <div class="card"><h2>{{ 'landing.forCandidates' | t }}</h2><p class="muted">{{ 'landing.forCandidatesText' | t }}</p></div>
        <div class="card"><h2>{{ 'landing.forReferrers' | t }}</h2><p class="muted">{{ 'landing.forReferrersText' | t }}</p></div>
      </div>
    </main>`,
})
export class LandingComponent {}
