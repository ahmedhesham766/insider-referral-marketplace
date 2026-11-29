import { HttpErrorResponse } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { AR } from './ar';
import { AR_5_7 } from './ar-phase5-7';
import { EN } from './en';
import { EN_5_7 } from './en-phase5-7';
import { I18n } from './i18n.service';

describe('I18n', () => {
  let i18n: I18n;

  beforeEach(() => {
    localStorage.removeItem('ir.lang');
    TestBed.configureTestingModule({});
    i18n = TestBed.inject(I18n);
  });

  it('defaults to Arabic and flips the document to RTL', () => {
    TestBed.flushEffects();
    expect(i18n.lang()).toBe('ar');
    expect(document.documentElement.dir).toBe('rtl');
    i18n.toggle();
    TestBed.flushEffects();
    expect(document.documentElement.dir).toBe('ltr');
  });

  it('fills placeholders and falls back to the key', () => {
    i18n.lang.set('en');
    expect(i18n.t('opp.remaining', { n: 3 })).toBe('3 spots left');
    expect(i18n.t('no.such.key')).toBe('no.such.key');
  });

  it('maps backend error codes to localized text', () => {
    i18n.lang.set('en');
    const err = new HttpErrorResponse({ status: 409, error: { code: 'ACTIVE_REQUEST_EXISTS', message: 'x' } });
    expect(i18n.error(err)).toBe('You already have an active request for this opportunity.');
    expect(i18n.error(new HttpErrorResponse({ status: 0 }))).toBe('Cannot reach the server.');
    const unknown = new HttpErrorResponse({ status: 400, error: { code: 'SOMETHING_NEW', message: 'Server says hi' } });
    expect(i18n.error(unknown)).toBe('Server says hi');
  });

  it('has the same keys in Arabic and English', () => {
    const ar = Object.keys({ ...AR, ...AR_5_7 }).sort();
    const en = Object.keys({ ...EN, ...EN_5_7 }).sort();
    expect(ar.filter(k => !en.includes(k))).toEqual([]);
    expect(en.filter(k => !ar.includes(k))).toEqual([]);
  });
});
