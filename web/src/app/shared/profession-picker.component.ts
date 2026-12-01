import { Component, ElementRef, HostListener, computed, effect, inject, input, model, signal, untracked } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { TranslatePipe } from '../core/i18n/i18n.service';
import { Profession, ProfessionOption, TaxonomyService, norm } from '../core/taxonomy.service';

/**
 * Pick a profession for any field: type "mech", "civil", "account", "backend"... and choose a specialization,
 * or a whole field ("All of Engineering") when {@code allowField} is on (filters, job alerts).
 * Empty = any profession.
 */
@Component({
  selector: 'app-profession-picker',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  styles: [`
    :host { display: block; position: relative; min-width: 0; }
    .box { position: relative; }
    .box input { width: 100%; padding-inline-end: 2rem; }
    .clear { position: absolute; inset-inline-end: .35rem; top: 50%; transform: translateY(-50%); min-height: 0; height: 26px; width: 26px;
      padding: 0; border-radius: 50%; background: transparent; color: var(--muted); border: 0; }
    .clear:hover { background: var(--surface-2); color: var(--text); }
    .list { position: absolute; inset-inline: 0; top: calc(100% + 4px); z-index: 30; max-height: 320px; overflow-y: auto; min-width: 260px;
      background: var(--surface); border: 1px solid var(--line); border-radius: var(--radius-sm); box-shadow: var(--shadow-lg);
      padding: .3rem; margin: 0; list-style: none; }
    .opt { padding: .45rem .6rem; border-radius: 6px; cursor: pointer; display: flex; justify-content: space-between; gap: .5rem; }
    .opt.field { font-weight: 700; margin-top: .25rem; }
    .opt.field.disabled { cursor: default; color: var(--muted); font-size: .78rem; text-transform: uppercase; letter-spacing: .04em; }
    .opt.spec { padding-inline-start: 1.2rem; }
    .opt.active:not(.disabled), .opt:not(.disabled):hover { background: var(--surface-2); }
    .opt small { color: var(--muted); font-weight: 400; }
    .none { padding: .6rem; color: var(--muted); }
  `],
  template: `
    <div class="box">
      <input type="text" [(ngModel)]="query" name="profession" autocomplete="off" role="combobox" aria-autocomplete="list"
             [attr.aria-expanded]="open()" [attr.aria-label]="(placeholder() || 'tx.anyProfession') | t"
             [placeholder]="(placeholder() || 'tx.anyProfession') | t"
             (ngModelChange)="typed()" (focus)="openList()" (click)="openList()" (keydown)="key($event)">
      @if (value()?.field || value()?.specialization) {
        <button type="button" class="clear" (click)="clear()" [attr.aria-label]="'common.clear' | t">✕</button>
      }
    </div>
    @if (open()) {
      <ul class="list" role="listbox">
        @for (o of shown(); track o.kind + o.code; let i = $index) {
          <li role="option" class="opt" [class.field]="o.kind === 'field'" [class.spec]="o.kind === 'spec'"
              [class.disabled]="o.kind === 'field' && !allowField()" [class.active]="active() === i"
              [attr.aria-selected]="active() === i" [attr.aria-disabled]="o.kind === 'field' && !allowField() ? true : null"
              [attr.aria-label]="o.kind === 'field' ? (allowField() ? ('tx.allOf' | t: { field: o.name }) : o.name) : o.name + ', ' + o.field.name"
              (mousedown)="$event.preventDefault(); pick(o)">
            <span>{{ o.kind === 'field' && allowField() ? ('tx.allOf' | t: { field: o.name }) : o.name }}</span>
            @if (o.kind === 'spec' && query.trim()) { <small>{{ o.field.name }}</small> }
          </li>
        } @empty {
          <li class="none">{{ 'tx.noMatch' | t }}</li>
        }
      </ul>
    }`,
})
export class ProfessionPickerComponent {
  value = model<Profession | null>(null);
  /** Filters and alerts may pick a whole field; posting needs one specialization. */
  allowField = input(true);
  placeholder = input<string>('');

  private tx = inject(TaxonomyService);
  private host = inject(ElementRef<HTMLElement>);
  query = '';
  open = signal(false);
  active = signal(-1);
  private q = signal('');

  constructor() {
    this.tx.load();
    // show the chosen profession's name once the categories are loaded, and when the parent changes the value
    effect(() => {
      this.tx.data();
      const v = this.value();
      untracked(() => { if (!this.open()) this.query = this.label(v); });
    });
  }

  /** Options for what was typed: matching specializations (with their field), and fields whose name matches. */
  shown = computed<ProfessionOption[]>(() => {
    const all = this.tx.options();
    const q = norm(this.q().trim());
    if (!q) return all;
    // each typed word must start a word of the name ("mech eng" → Mechanical Engineering; "struct" ≠ Infrastructure)
    const words = q.split(/\s+/);
    const hit = (o: ProfessionOption) => words.every(w => o.words.some(x => x.startsWith(w)));
    const fields = new Set(all.filter(o => o.kind === 'field' && hit(o)).map(o => o.code));
    return all.filter(o => (o.kind === 'field' ? fields.has(o.code) || all.some(x => x.kind === 'spec' && x.field.code === o.code && hit(x))
      : hit(o) || fields.has(o.field.code)));
  });

  /** Show the chosen profession's name in the box. */
  syncText() {
    const v = this.value();
    this.query = this.label(v);
  }

  private label(v: Profession | null) {
    if (!v) return '';
    if (v.specialization) return this.tx.professionLabel(v);
    return v.field ? this.tx.fieldName(v.field) : '';
  }

  openList() {
    // show everything when the box holds the current choice; filter once the user types
    this.q.set(this.query === this.label(this.value()) ? '' : this.query);
    this.open.set(true);
    this.active.set(-1);
  }

  typed() {
    this.q.set(this.query);
    this.open.set(true);
    this.active.set(this.shown().findIndex(o => this.selectable(o)));
    if (!this.query.trim()) this.value.set(null);
  }

  pick(o: ProfessionOption) {
    if (!this.selectable(o)) return;
    this.value.set(o.kind === 'field' ? { field: o.code, specialization: null } : { field: o.field.code, specialization: o.code });
    this.query = o.name;
    this.open.set(false);
  }

  clear() {
    this.value.set(null);
    this.query = '';
    this.q.set('');
  }

  private selectable(o: ProfessionOption) { return o.kind === 'spec' || this.allowField(); }

  key(e: KeyboardEvent) {
    const list = this.shown();
    if (!this.open() && (e.key === 'ArrowDown' || e.key === 'Enter')) { this.openList(); e.preventDefault(); return; }
    const step = (d: number) => {
      let i = this.active();
      for (let n = 0; n < list.length; n++) {
        i = (i + d + list.length) % list.length;
        if (this.selectable(list[i])) { this.active.set(i); return; }
      }
    };
    if (e.key === 'ArrowDown') { e.preventDefault(); step(1); }
    else if (e.key === 'ArrowUp') { e.preventDefault(); step(-1); }
    else if (e.key === 'Enter') {
      if (this.active() >= 0) { e.preventDefault(); this.pick(list[this.active()]); }
    } else if (e.key === 'Escape') { this.open.set(false); this.syncText(); }
  }

  @HostListener('document:click', ['$event'])
  outside(e: Event) {
    if (this.open() && !this.host.nativeElement.contains(e.target as Node)) { this.open.set(false); this.syncText(); }
  }
}
