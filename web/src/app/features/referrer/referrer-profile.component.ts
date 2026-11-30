import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { Api } from '../../core/api.service';
import { DisplayMode, PayoutMode, PayoutPreview, ReferrerProfile } from '../../core/api.models';
import { I18n, TranslatePipe } from '../../core/i18n/i18n.service';
import { Toast, TrackRecordComponent, SkeletonComponent } from '../../shared/shared';

@Component({
  selector: 'app-referrer-profile',
  standalone: true,
  imports: [FormsModule, RouterLink, TranslatePipe, TrackRecordComponent, SkeletonComponent],
  template: `
    <main class="container stack">
      <h1>{{ 'ref.profileTitle' | t }}</h1>
      @if (profile(); as p) {
        @if (p.verificationStatus !== 'VERIFIED') {
          <div class="notice warn row spread">
            <span>{{ 'ref.notVerified' | t }}</span>
            <a class="btn" routerLink="/referrer/verification">{{ 'ref.verifyNow' | t }}</a>
          </div>
        } @else {
          <div class="row"><span class="badge verified">✓ {{ 'opp.verified' | t }}</span>
            <span class="muted">{{ p.roleTitle }} · {{ p.companyName }}</span></div>
        }

        <div class="grid">
          <section class="card stack">
            <label>{{ 'auth.fullName' | t }} <input [(ngModel)]="fullName" name="fn"></label>
            <fieldset class="stack" style="border:0;padding:0;margin:0">
              <legend style="font-weight:600">{{ 'ref.displayMode' | t }}</legend>
              <label class="inline"><input type="radio" name="dm" value="PUBLIC" [(ngModel)]="displayMode"> {{ 'ref.public' | t }}</label>
              <label class="inline"><input type="radio" name="dm" value="ANONYMOUS" [(ngModel)]="displayMode"> {{ 'ref.anonymous' | t }}</label>
              <span class="muted small">{{ 'ref.anonNote' | t }}</span>
            </fieldset>
            <label>{{ 'ref.photo' | t }} <span class="muted small">({{ 'common.optional' | t }})</span>
              <input type="file" accept="image/png,image/jpeg,image/webp" (change)="uploadPhoto($event)">
            </label>
          </section>

          <section class="card stack">
            <fieldset class="stack" style="border:0;padding:0;margin:0">
              <legend style="font-weight:600">{{ 'ref.payout' | t }}</legend>
              <label class="inline"><input type="radio" name="pm" value="DIRECT" [(ngModel)]="payoutMode">
                {{ 'ref.payoutDirect' | t: { pct: preview()?.directCommissionPct } }}</label>
              <label class="inline"><input type="radio" name="pm" value="PLATFORM" [(ngModel)]="payoutMode">
                {{ 'ref.payoutPlatform' | t: { pct: preview()?.platformCommissionPct } }}</label>
            </fieldset>
            @if (preview(); as pv) {
              <p class="muted small">{{ 'ref.netPreview' | t: { price: pv.price, net: payoutMode === 'DIRECT' ? pv.directNet : pv.platformNet } }}</p>
            }
            @if (payoutMode === 'DIRECT') {
              <label>{{ 'ref.instapay' | t }} <input [(ngModel)]="instapay" name="ip" dir="ltr"></label>
            }
          </section>

          <section class="card stack">
            <h3>{{ 'ref.stats' | t }}</h3>
            <app-track [stats]="p.stats" />
            <span class="small muted">{{ p.stats.requestsAccepted }} {{ 'status.ACCEPTED' | t }}</span>
          </section>
        </div>
        <div><button (click)="save()">{{ 'common.save' | t }}</button></div>
      } @else {
        <app-skeleton />
      }
    </main>`,
})
export class ReferrerProfileComponent implements OnInit {
  private api = inject(Api);
  private i18n = inject(I18n);
  private toast = inject(Toast);
  profile = signal<ReferrerProfile | null>(null);
  preview = signal<PayoutPreview | null>(null);
  fullName = '';
  displayMode: DisplayMode = 'PUBLIC';
  payoutMode: PayoutMode = 'DIRECT';
  instapay = '';

  ngOnInit() {
    this.api.referrerProfile().subscribe(p => this.apply(p));
    this.api.payoutPreview().subscribe(p => this.preview.set(p));
  }

  private apply(p: ReferrerProfile) {
    this.profile.set(p);
    this.fullName = p.fullName;
    this.displayMode = p.displayMode;
    this.payoutMode = p.payoutMode;
    this.instapay = p.instapayNumber ?? '';
  }

  save() {
    this.api.updateReferrerProfile({
      fullName: this.fullName.trim(), displayMode: this.displayMode, payoutMode: this.payoutMode,
      instapayNumber: this.instapay.trim() || undefined,
    }).subscribe({
      next: p => { this.apply(p); this.toast.ok(this.i18n.t('common.saved')); },
      error: e => this.toast.err(this.i18n.error(e)),
    });
  }

  uploadPhoto(ev: Event) {
    const file = (ev.target as HTMLInputElement).files?.[0];
    if (!file) return;
    this.api.upload('PHOTO', file).subscribe({
      next: f => this.api.updateReferrerProfile({ photoFileId: f.id }).subscribe({
        next: p => { this.apply(p); this.toast.ok(this.i18n.t('common.saved')); },
        error: e => this.toast.err(this.i18n.error(e)),
      }),
      error: e => this.toast.err(this.i18n.error(e)),
    });
  }
}
