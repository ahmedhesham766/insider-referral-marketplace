import { HttpClient } from '@angular/common/http';
import { Component, DestroyRef, ElementRef, HostListener, inject, input, model, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { Subject, debounceTime, of, switchMap } from 'rxjs';
import { TranslatePipe } from '../core/i18n/i18n.service';

/** Skills as chips: type and press Enter (or comma); known skills are suggested. "java" and "Java" are the same skill. */
@Component({
  selector: 'app-skills-input',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  styles: [`
    :host { display: block; position: relative; }
    .box { display: flex; flex-wrap: wrap; gap: .35rem; align-items: center; padding: .35rem .45rem; min-height: 42px;
      border: 1px solid var(--line); border-radius: var(--radius-sm); background: var(--surface); }
    .box:focus-within { border-color: var(--brand); box-shadow: var(--focus); }
    .chip { display: inline-flex; align-items: center; gap: .25rem; background: var(--brand-soft); color: var(--brand-soft-ink);
      border-radius: 999px; padding: .15rem .3rem .15rem .6rem; font-size: .85rem; font-weight: 600; }
    .chip button { min-height: 0; height: 20px; width: 20px; padding: 0; border-radius: 50%; background: transparent; color: inherit; border: 0; }
    .box input { border: 0; box-shadow: none; flex: 1; min-width: 140px; padding: .25rem; min-height: 0; background: transparent; }
    .box input:focus { box-shadow: none; }
    .list { position: absolute; inset-inline: 0; top: calc(100% + 4px); z-index: 30; background: var(--surface); border: 1px solid var(--line);
      border-radius: var(--radius-sm); box-shadow: var(--shadow-lg); padding: .3rem; margin: 0; list-style: none; }
    .list li { padding: .45rem .6rem; border-radius: 6px; cursor: pointer; }
    .list li.active, .list li:hover { background: var(--surface-2); }
  `],
  template: `
    <div class="box" (click)="focus()">
      @for (s of value(); track s) {
        <span class="chip">{{ s }}<button type="button" (click)="remove(s); $event.stopPropagation()" [attr.aria-label]="'common.remove' | t">✕</button></span>
      }
      @if (value().length < max()) {
        <input #inp type="text" [(ngModel)]="text" name="skill" autocomplete="off" maxlength="40"
               [placeholder]="(value().length ? 'tx.addSkill' : 'tx.skillsPlaceholder') | t" [attr.aria-label]="'tx.skills' | t"
               (ngModelChange)="search$.next($event)" (keydown)="key($event)" (blur)="add(text)">
      }
    </div>
    @if (suggestions().length) {
      <ul class="list" role="listbox">
        @for (s of suggestions(); track s; let i = $index) {
          <li role="option" [class.active]="active() === i" (mousedown)="$event.preventDefault(); add(s)">{{ s }}</li>
        }
      </ul>
    }`,
})
export class SkillsInputComponent {
  value = model<string[]>([]);
  max = input(15);

  private http = inject(HttpClient);
  private host = inject(ElementRef<HTMLElement>);
  text = '';
  suggestions = signal<string[]>([]);
  active = signal(-1);
  search$ = new Subject<string>();

  constructor() {
    this.search$.pipe(
      debounceTime(200),
      switchMap(q => (q.trim().length >= 1 ? this.http.get<string[]>('/api/v1/skills', { params: { q: q.trim() } }) : of([] as string[]))),
      takeUntilDestroyed(inject(DestroyRef)),
    ).subscribe(list => {
      const have = new Set(this.value().map(s => s.toLowerCase()));
      this.suggestions.set(list.filter(s => !have.has(s.toLowerCase())));
      this.active.set(-1);
    });
  }

  focus() { (this.host.nativeElement.querySelector('input') as HTMLInputElement | null)?.focus(); }

  add(raw: string) {
    const s = raw.replace(/,/g, ' ').trim().replace(/\s+/g, ' ');
    this.text = '';
    this.suggestions.set([]);
    if (!s || this.value().length >= this.max()) return;
    if (this.value().some(x => x.toLowerCase() === s.toLowerCase())) return;
    this.value.set([...this.value(), s.slice(0, 40)]);
  }

  remove(s: string) { this.value.set(this.value().filter(x => x !== s)); }

  key(e: KeyboardEvent) {
    const list = this.suggestions();
    if (e.key === 'Enter' || e.key === ',') {
      e.preventDefault();
      this.add(this.active() >= 0 ? list[this.active()] : this.text);
    } else if (e.key === 'Backspace' && !this.text && this.value().length) {
      this.value.set(this.value().slice(0, -1));
    } else if (e.key === 'ArrowDown' && list.length) {
      e.preventDefault(); this.active.set((this.active() + 1) % list.length);
    } else if (e.key === 'ArrowUp' && list.length) {
      e.preventDefault(); this.active.set((this.active() - 1 + list.length) % list.length);
    } else if (e.key === 'Escape') {
      this.suggestions.set([]);
    }
  }

  @HostListener('document:click', ['$event'])
  outside(e: Event) { if (!this.host.nativeElement.contains(e.target as Node)) this.suggestions.set([]); }
}
