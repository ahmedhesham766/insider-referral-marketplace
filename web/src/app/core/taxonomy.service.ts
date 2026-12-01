import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';

/** A code with its name, e.g. { code: 'mechanical-engineering', name: 'Mechanical Engineering' }. */
export interface Label { code: string; name: string; }
export interface TxSpecialization extends Label { active?: boolean; }
export interface TxField extends Label { active?: boolean; specializations: TxSpecialization[]; }
export interface Taxonomy { fields: TxField[]; industries: (Label & { active?: boolean })[]; seniorities: string[]; }

/** What a profession picker holds: a whole field, or one specialization (with its field). */
export interface Profession { field?: string | null; specialization?: string | null; }

/** One row of the profession picker. */
export interface ProfessionOption { kind: 'field' | 'spec'; code: string; name: string; field: TxField; search: string; words: string[]; }

/**
 * Job categories for every profession (see docs/job-taxonomy.md): field → specialization, industries, levels.
 * Loaded once from the server; small and rarely changed.
 */
@Injectable({ providedIn: 'root' })
export class TaxonomyService {
  private http = inject(HttpClient);
  readonly data = signal<Taxonomy | null>(null);
  private loading = false;

  readonly fields = computed(() => this.data()?.fields ?? []);
  readonly industries = computed(() => this.data()?.industries ?? []);
  readonly seniorities = computed(() => this.data()?.seniorities ?? ['INTERN', 'JUNIOR', 'MID', 'SENIOR', 'LEAD', 'MANAGER', 'DIRECTOR', 'EXECUTIVE']);

  /** Fields followed by their specializations, ready for searching. */
  readonly options = computed<ProfessionOption[]>(() => this.fields().flatMap(f => [
    { kind: 'field' as const, code: f.code, name: f.name, field: f, search: norm(f.name), words: words(f.name) },
    ...f.specializations.map(s => ({ kind: 'spec' as const, code: s.code, name: s.name, field: f, search: norm(s.name + ' ' + f.name),
      words: words(s.name + ' ' + f.name) })),
  ]));

  load() {
    if (this.data() || this.loading) return;
    this.loading = true;
    this.http.get<Taxonomy>('/api/v1/taxonomy').subscribe({
      next: t => this.data.set(t),
      error: () => { this.loading = false; },
    });
  }

  /** Force a fresh copy (after the admin changed something). */
  reload() { this.loading = false; this.data.set(null); this.load(); }

  fieldName(code?: string | null) { return this.fields().find(f => f.code === code)?.name ?? ''; }
  specialization(code?: string | null): { spec: TxSpecialization; field: TxField } | null {
    for (const f of this.fields()) {
      const s = f.specializations.find(x => x.code === code);
      if (s) return { spec: s, field: f };
    }
    return null;
  }
  industryName(code?: string | null) { return this.industries().find(i => i.code === code)?.name ?? ''; }

  /** "Mechanical Engineering" or "All of Engineering" for a picked profession. */
  professionLabel(p?: Profession | null): string {
    if (p?.specialization) return this.specialization(p.specialization)?.spec.name ?? '';
    if (p?.field) return this.fieldName(p.field);
    return '';
  }
}

/** Lower-case without accents, for matching what people type. */
export const norm = (s: string) => s.normalize('NFKD').replace(/\p{M}/gu, '').toLowerCase().replace(/&/g, 'and');

/** The words of a name, for "starts with" matching ("UI/UX Design" → ui, ux, design). */
const words = (s: string) => norm(s).split(/[^\p{L}\p{N}]+/u).filter(Boolean);
