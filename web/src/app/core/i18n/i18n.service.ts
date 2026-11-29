import { DOCUMENT } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Injectable, Pipe, PipeTransform, effect, inject, signal } from '@angular/core';
import { AR } from './ar';
import { EN as EN_BASE } from './en';
import { AR_5_7 } from './ar-phase5-7';
import { EN_5_7 } from './en-phase5-7';

const AR_ALL = { ...AR, ...AR_5_7 };
const EN = { ...EN_BASE, ...EN_5_7 };

export type Lang = 'ar' | 'en';
const DICTS: Record<Lang, Record<string, string>> = { ar: AR_ALL, en: EN };
const KEY = 'ir.lang';

/** Runtime AR/EN switch. Arabic is the default and flips the whole document to RTL. */
@Injectable({ providedIn: 'root' })
export class I18n {
  private doc = inject(DOCUMENT);
  readonly lang = signal<Lang>((localStorage.getItem(KEY) as Lang) || 'ar');

  constructor() {
    effect(() => {
      const l = this.lang();
      localStorage.setItem(KEY, l);
      this.doc.documentElement.lang = l;
      this.doc.documentElement.dir = l === 'ar' ? 'rtl' : 'ltr';
    });
  }

  toggle() { this.lang.set(this.lang() === 'ar' ? 'en' : 'ar'); }

  t(key: string, params?: Record<string, unknown>): string {
    const s = DICTS[this.lang()][key] ?? EN[key] ?? key;
    return params ? s.replace(/\{(\w+)\}/g, (_, k) => String(params[k] ?? '')) : s;
  }

  has(key: string) { return key in DICTS[this.lang()] || key in EN; }

  /** Backend error -> localized message, keyed on the stable error code. */
  error(err: unknown): string {
    if (err instanceof HttpErrorResponse) {
      if (err.status === 0) return this.t('err.network');
      const code = err.error?.code as string | undefined;
      if (code && this.has('err.' + code)) return this.t('err.' + code);
      if (err.error?.message) return err.error.message;
    }
    return this.t('err.generic');
  }

  date(iso?: string | null, withTime = true): string {
    if (!iso) return '';
    return new Intl.DateTimeFormat(this.lang() === 'ar' ? 'ar-EG' : 'en-GB', {
      dateStyle: 'medium', ...(withTime ? { timeStyle: 'short' } : {}), timeZone: 'Africa/Cairo',
    }).format(new Date(iso));
  }

  money(n?: number | null): string {
    if (n === undefined || n === null) return '';
    return new Intl.NumberFormat(this.lang() === 'ar' ? 'ar-EG' : 'en-US', { maximumFractionDigits: 2 }).format(n)
      + ' ' + this.t('common.egp');
  }
}

@Pipe({ name: 't', pure: false, standalone: true })
export class TranslatePipe implements PipeTransform {
  private i18n = inject(I18n);
  transform(key: string, params?: Record<string, unknown>): string { return this.i18n.t(key, params); }
}
