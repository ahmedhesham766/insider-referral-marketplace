import { Component, DestroyRef, ElementRef, OnInit, ViewChild, inject, input, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormsModule } from '@angular/forms';
import { filter, interval } from 'rxjs';
import { Api } from '../../core/api.service';
import { ChatMessage } from '../../core/api.models';
import { I18n, TranslatePipe } from '../../core/i18n/i18n.service';
import { Realtime } from '../../core/realtime.service';
import { Toast } from '../../shared/shared';

/** Live 1:1 chat for a request (spec 6.5). Messages arrive over WebSocket; a slow poll covers gaps. */
@Component({
  selector: 'app-chat-panel',
  standalone: true,
  imports: [FormsModule, TranslatePipe],
  styles: [`
    .log { max-height: 420px; overflow-y: auto; display: flex; flex-direction: column; gap: .5rem; padding: .25rem; }
    .msg { max-width: 80%; padding: .5rem .75rem; border-radius: 12px; background: #eef0f3; align-self: flex-start; }
    .msg.mine { background: var(--brand-soft); align-self: flex-end; }
    .msg.platform { background: #fff4e0; align-self: center; max-width: 90%; border: 1px solid #f3d9a4; }
    .meta { font-size: .72rem; color: var(--muted); margin-top: .15rem; }
    .composer { display: flex; gap: .5rem; align-items: flex-end; }
    .composer textarea { flex: 1; min-height: 44px; }
  `],
  template: `
    <section class="card stack">
      <div class="row spread">
        <h3>{{ 'chat.title' | t }}</h3>
        <span class="muted small">{{ 'chat.maskNote' | t }}</span>
      </div>
      <div class="log" #log>
        @if (messages().length === 0) { <p class="muted small">{{ 'chat.empty' | t }}</p> }
        @for (m of messages(); track m.id) {
          <div class="msg" [class.mine]="m.mine" [class.platform]="m.senderRole === 'ADMIN' && !m.mine">
            @if (m.body) { <div class="user-text" style="white-space:pre-line">{{ m.body }}</div> }
            @if (m.attachmentFileId) {
              <button class="link small" (click)="open(m.attachmentFileId)">📎 {{ 'chat.attachment' | t }}</button>
            }
            <div class="meta">{{ (m.mine ? 'chat.you' : m.senderRole === 'ADMIN' ? 'chat.platform' : 'actor.' + m.senderRole) | t }} · {{ i18n.date(m.createdAt) }}</div>
          </div>
        }
      </div>
      @if (canWrite()) {
        <form class="composer" (ngSubmit)="send()">
          <textarea name="body" [(ngModel)]="text" maxlength="4000" [placeholder]="'chat.placeholder' | t"
                    (keydown.enter)="onEnter($event)"></textarea>
          <label class="btn secondary" style="cursor:pointer" [title]="'chat.attach' | t">
            📎<input type="file" accept="image/png,image/jpeg,image/webp,application/pdf" hidden (change)="attach($event)">
          </label>
          <button type="submit" [disabled]="busy() || !text.trim()">{{ 'chat.send' | t }}</button>
        </form>
      } @else {
        <p class="muted small">{{ 'chat.readOnly' | t }}</p>
      }
    </section>`,
})
export class ChatPanelComponent implements OnInit {
  requestId = input.required<number>();
  canWrite = input(false);
  @ViewChild('log') log?: ElementRef<HTMLDivElement>;

  private api = inject(Api);
  private realtime = inject(Realtime);
  private toast = inject(Toast);
  private destroyRef = inject(DestroyRef);
  i18n = inject(I18n);

  messages = signal<ChatMessage[]>([]);
  busy = signal(false);
  text = '';

  ngOnInit() {
    this.api.chat(this.requestId()).subscribe(list => this.set(list));
    this.realtime.chat$.pipe(filter(m => m.requestId === this.requestId()), takeUntilDestroyed(this.destroyRef))
      .subscribe(m => this.add([m]));
    this.realtime.reconnected$.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.catchUp());
    interval(30_000).pipe(takeUntilDestroyed(this.destroyRef)).subscribe(() => this.catchUp());
  }

  onEnter(e: Event) {
    const k = e as KeyboardEvent;
    if (!k.shiftKey) { k.preventDefault(); this.send(); }
  }

  send() {
    const body = this.text.trim();
    if (!body) return;
    this.busy.set(true);
    this.api.sendChat(this.requestId(), body).subscribe({
      next: m => { this.text = ''; this.busy.set(false); this.add([m]); },
      error: e => { this.busy.set(false); this.toast.err(this.i18n.error(e)); },
    });
  }

  attach(ev: Event) {
    const input = ev.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) return;
    this.busy.set(true);
    this.api.upload('CHAT_ATTACHMENT', file).subscribe({
      next: f => this.api.sendChat(this.requestId(), undefined, f.id).subscribe({
        next: m => { this.busy.set(false); this.add([m]); },
        error: e => { this.busy.set(false); this.toast.err(this.i18n.error(e)); },
      }),
      error: e => { this.busy.set(false); this.toast.err(this.i18n.error(e)); },
    });
  }

  open(fileId: number) {
    this.api.downloadUrl(fileId).subscribe({ next: d => window.open(d.url, '_blank', 'noopener'), error: e => this.toast.err(this.i18n.error(e)) });
  }

  private catchUp() {
    const last = this.messages().at(-1)?.id;
    this.api.chat(this.requestId(), last).subscribe({ next: list => this.add(list), error: () => {} });
  }

  private set(list: ChatMessage[]) { this.messages.set(list); this.scroll(); }

  private add(list: ChatMessage[]) {
    if (list.length === 0) return;
    const seen = new Set(this.messages().map(m => m.id));
    const fresh = list.filter(m => !seen.has(m.id));
    if (fresh.length === 0) return;
    this.messages.update(cur => [...cur, ...fresh].sort((a, b) => a.id - b.id));
    this.scroll();
  }

  private scroll() {
    setTimeout(() => { const el = this.log?.nativeElement; if (el) el.scrollTop = el.scrollHeight; });
  }
}
