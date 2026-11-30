import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Api } from '../../core/api.service';
import { CandidateProfile, Company, Interest, PointsBalance } from '../../core/api.models';
import { I18n, TranslatePipe } from '../../core/i18n/i18n.service';
import { ROLE_CATEGORIES, SENIORITIES, Toast, SkeletonComponent } from '../../shared/shared';

@Component({
  selector: 'app-candidate-profile',
  standalone: true,
  imports: [FormsModule, TranslatePipe, SkeletonComponent],
  template: `
    <main class="container stack">
      <h1>{{ 'candidate.profileTitle' | t }}</h1>

      @if (profile(); as p) {
        <div class="grid">
          <section class="card stack">
            <label>{{ 'auth.fullName' | t }} <input [(ngModel)]="fullName" name="fullName"></label>
            <button (click)="saveName()" [disabled]="!fullName.trim()">{{ 'common.save' | t }}</button>
          </section>

          <section class="card stack">
            <h3>{{ 'candidate.points' | t }}</h3>
            @if (points(); as pt) {
              <div style="font-size:2rem;font-weight:700">{{ pt.balance }}</div>
              <p class="muted small">{{ 'candidate.pointsText' | t: { balance: pt.balance, daily: pt.dailyAllowance } }}</p>
            }
          </section>

          <section class="card stack">
            <h3>{{ 'candidate.cv' | t }}</h3>
            @if (p.defaultCvFileId) {
              <button class="link" (click)="openCv(p.defaultCvFileId)">{{ 'candidate.cvCurrent' | t }} ↗</button>
            }
            <label>{{ 'candidate.cvUpload' | t }}
              <input type="file" accept="application/pdf" (change)="uploadCv($event)" [disabled]="uploading()">
            </label>
          </section>
        </div>

        <section class="card stack">
          <h2>{{ 'candidate.interests' | t }}</h2>
          <p class="muted small">{{ 'candidate.interestsText' | t }}</p>
          @for (it of interests; track $index) {
            <div class="row">
              <select [(ngModel)]="it.roleCategory" [name]="'rc' + $index">
                <option [ngValue]="null">{{ 'opp.allRoles' | t }}</option>
                @for (r of roles; track r) { <option [ngValue]="r">{{ 'roleCat.' + r | t }}</option> }
              </select>
              <select [(ngModel)]="it.companyId" [name]="'co' + $index">
                <option [ngValue]="null">{{ 'candidate.anyCompany' | t }}</option>
                @for (c of companies(); track c.id) { <option [ngValue]="c.id">{{ c.name }}</option> }
              </select>
              <select [(ngModel)]="it.seniority" [name]="'se' + $index">
                <option [ngValue]="null">{{ 'opp.allSeniority' | t }}</option>
                @for (s of seniorities; track s) { <option [ngValue]="s">{{ 'seniority.' + s | t }}</option> }
              </select>
              <button class="secondary" (click)="interests.splice($index, 1)">{{ 'candidate.remove' | t }}</button>
            </div>
          }
          <div class="row">
            <button class="secondary" (click)="addInterest()" [disabled]="interests.length >= 20">+ {{ 'candidate.addInterest' | t }}</button>
            <button (click)="saveInterests()">{{ 'common.save' | t }}</button>
          </div>
        </section>
      } @else {
        <app-skeleton />
      }
    </main>`,
})
export class CandidateProfileComponent implements OnInit {
  private api = inject(Api);
  private i18n = inject(I18n);
  private toast = inject(Toast);
  roles = ROLE_CATEGORIES;
  seniorities = SENIORITIES;
  profile = signal<CandidateProfile | null>(null);
  points = signal<PointsBalance | null>(null);
  companies = signal<Company[]>([]);
  uploading = signal(false);
  fullName = '';
  interests: Interest[] = [];

  ngOnInit() {
    this.api.candidateProfile().subscribe(p => { this.profile.set(p); this.fullName = p.fullName; });
    this.api.points().subscribe(p => this.points.set(p));
    this.api.interests().subscribe(l => (this.interests = l.map(i => ({ roleCategory: null, companyId: null, seniority: null, ...i }))));
    this.api.companies().subscribe(c => this.companies.set(c));
  }

  saveName() {
    this.api.updateCandidateProfile({ fullName: this.fullName.trim() }).subscribe({
      next: p => { this.profile.set(p); this.toast.ok(this.i18n.t('common.saved')); },
      error: e => this.toast.err(this.i18n.error(e)),
    });
  }

  uploadCv(ev: Event) {
    const file = (ev.target as HTMLInputElement).files?.[0];
    if (!file) return;
    this.uploading.set(true);
    this.api.upload('CV', file).subscribe({
      next: f => this.api.updateCandidateProfile({ defaultCvFileId: f.id }).subscribe({
        next: p => { this.profile.set(p); this.uploading.set(false); this.toast.ok(this.i18n.t('candidate.cvUploaded')); },
        error: e => { this.uploading.set(false); this.toast.err(this.i18n.error(e)); },
      }),
      error: e => { this.uploading.set(false); this.toast.err(this.i18n.error(e)); },
    });
  }

  openCv(id: number) {
    this.api.downloadUrl(id).subscribe({ next: d => window.open(d.url, '_blank', 'noopener'), error: e => this.toast.err(this.i18n.error(e)) });
  }

  addInterest() { this.interests.push({ roleCategory: null, companyId: null, seniority: null }); }

  saveInterests() {
    const list = this.interests.filter(i => i.roleCategory || i.companyId);
    this.api.replaceInterests(list).subscribe({
      next: l => { this.interests = l; this.toast.ok(this.i18n.t('common.saved')); },
      error: e => this.toast.err(this.i18n.error(e)),
    });
  }
}
