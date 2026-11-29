import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api } from '../../core/api.service';
import { Company, Opportunity, Page } from '../../core/api.models';
import { I18n, TranslatePipe } from '../../core/i18n/i18n.service';
import { ROLE_CATEGORIES, SENIORITIES } from '../../shared/shared';

@Component({
  selector: 'app-opportunity-list',
  standalone: true,
  imports: [FormsModule, RouterLink, TranslatePipe],
  template: `
    <main class="container stack">
      <h1>{{ 'nav.opportunities' | t }}</h1>
      <form class="card row" (ngSubmit)="search(0)">
        <input name="q" [(ngModel)]="f.q" [placeholder]="'opp.searchPlaceholder' | t" style="flex:2;min-width:160px">
        <select name="role" [(ngModel)]="f.roleCategory">
          <option value="">{{ 'opp.allRoles' | t }}</option>
          @for (r of roles; track r) { <option [value]="r">{{ 'roleCat.' + r | t }}</option> }
        </select>
        <select name="sen" [(ngModel)]="f.seniority">
          <option value="">{{ 'opp.allSeniority' | t }}</option>
          @for (s of seniorities; track s) { <option [value]="s">{{ 'seniority.' + s | t }}</option> }
        </select>
        <select name="co" [(ngModel)]="f.companyId">
          <option [ngValue]="undefined">{{ 'candidate.anyCompany' | t }}</option>
          @for (c of companies(); track c.id) { <option [ngValue]="c.id">{{ c.name }}</option> }
        </select>
        <input name="loc" [(ngModel)]="f.location" [placeholder]="'opp.location' | t" style="width:140px">
        <button type="submit">{{ 'common.search' | t }}</button>
      </form>

      @if (page(); as p) {
        @if (p.content.length === 0) { <p class="muted">{{ 'opp.noResults' | t }}</p> }
        <div class="grid">
          @for (o of p.content; track o.id) {
            <a class="card stack" [routerLink]="['/opportunities', o.id]" style="color:inherit;text-decoration:none">
              <div class="muted small">{{ o.companyName }}</div>
              <h3>{{ o.title }}</h3>
              <div class="row small">
                <span class="badge">{{ 'roleCat.' + o.roleCategory | t }}</span>
                @if (o.seniority) { <span class="badge" data-tone="muted">{{ 'seniority.' + o.seniority | t }}</span> }
                @if (o.location) { <span class="muted">{{ o.location }}</span> }
                @if (o.workMode) { <span class="badge" data-tone="muted">{{ 'workMode.' + o.workMode | t }}</span> }
                @if (o.internal) { <span class="badge" data-tone="info">{{ 'opp.internal' | t }}</span> }
              </div>
              <div class="muted small">{{ 'opp.referrers' | t: { n: o.openOffers } }} · {{ i18n.date(o.createdAt, false) }}</div>
            </a>
          }
        </div>
        @if (p.totalPages > 1) {
          <div class="row">
            <button class="secondary" [disabled]="p.number === 0" (click)="search(p.number - 1)">{{ 'common.prev' | t }}</button>
            <span class="muted">{{ 'common.page' | t: { n: p.number + 1 } }} / {{ p.totalPages }}</span>
            <button class="secondary" [disabled]="p.number + 1 >= p.totalPages" (click)="search(p.number + 1)">{{ 'common.next' | t }}</button>
          </div>
        }
      } @else {
        <p class="muted">{{ 'common.loading' | t }}</p>
      }
    </main>`,
})
export class OpportunityListComponent implements OnInit {
  private api = inject(Api);
  i18n = inject(I18n);
  roles = ROLE_CATEGORIES;
  seniorities = SENIORITIES;
  page = signal<Page<Opportunity> | null>(null);
  companies = signal<Company[]>([]);
  f: { q?: string; roleCategory: string; seniority: string; companyId?: number; location?: string } = { roleCategory: '', seniority: '' };

  ngOnInit() {
    this.api.companies().subscribe(c => this.companies.set(c));
    this.search(0);
  }

  search(page: number) {
    this.api.searchOpportunities({ ...this.f, page, size: 18 }).subscribe(p => this.page.set(p));
  }
}
