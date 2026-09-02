import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { ToolbarComponent, ToolbarCommand } from '../../../../shared/components/toolbar';
import { MentionSuggestionsComponent } from '../mention-suggestions/mention-suggestions.component';
import { MessageStore } from '../../store/message.store';
import { WorkspaceMemberDto } from '../../models/message-dto.model';
import { TextUtils } from '../../../../utils';

@Component({
  selector: 'app-message-composer',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [ToolbarComponent, MentionSuggestionsComponent],
  templateUrl: './message-composer.component.html',
  styleUrl: './message-composer.component.scss',
  host: { class: 'composer' },
})
export class MessageComposerComponent {
  private readonly messageStore = inject(MessageStore);
  private readonly inputRef = viewChild<ElementRef<HTMLInputElement>>('input');

  readonly channelName = input.required<string>();
  readonly typingUserName = input<string | null>(null);
  readonly send = output<string>();

  protected readonly text = signal('');
  protected readonly mentionQuery = signal<string | null>(null);
  protected readonly mentionStart = signal<number | null>(null);
  protected readonly activeIndex = signal(0);

  protected readonly formatCommands: (ToolbarCommand | '|')[] = [
    { id: 'bold', glyph: 'B', style: 'bold', label: 'Negrita' },
    { id: 'italic', glyph: 'I', style: 'italic', label: 'Cursiva' },
    { id: 'strike', glyph: 'S', style: 'strike', label: 'Tachado' },
    { id: 'code', glyph: '</>', style: 'code', label: 'Código' },
    { id: 'quote', glyph: '❝', label: 'Cita' },
    { id: 'list', glyph: '≡', label: 'Lista' },
    { id: 'ordered-list', glyph: '1.', style: 'code', label: 'Lista numerada' },
  ];

  protected readonly members = computed<readonly WorkspaceMemberDto[]>(
    () => this.messageStore.workspaceMembers() as readonly WorkspaceMemberDto[]
  );

  protected readonly filteredMembers = computed<readonly WorkspaceMemberDto[]>(() => {
    const query = this.mentionQuery();
    if (query === null) {
      return [];
    }
    const lowered = query.toLowerCase();
    return this.members()
      .filter(
        m => m.username.toLowerCase().includes(lowered) || m.name.toLowerCase().includes(lowered)
      )
      .slice(0, 5);
  });

  protected readonly showSuggestions = computed(
    () => this.mentionQuery() !== null && this.filteredMembers().length > 0
  );

  protected onInput(value: string): void {
    this.text.set(value);
    this.updateMentionState();
  }

  protected onKeydown(event: KeyboardEvent): void {
    if (!this.showSuggestions()) {
      return;
    }
    if (event.key === 'ArrowDown') {
      event.preventDefault();
      const next = (this.activeIndex() + 1) % this.filteredMembers().length;
      this.activeIndex.set(next);
      return;
    }
    if (event.key === 'ArrowUp') {
      event.preventDefault();
      const prev =
        (this.activeIndex() - 1 + this.filteredMembers().length) % this.filteredMembers().length;
      this.activeIndex.set(prev);
      return;
    }
    if (event.key === 'Enter' || event.key === 'Tab') {
      const member = this.filteredMembers()[this.activeIndex()];
      if (member) {
        event.preventDefault();
        this.selectMember(member);
      }
      return;
    }
    if (event.key === 'Escape') {
      event.preventDefault();
      this.clearMention();
    }
  }

  protected selectMember(member: WorkspaceMemberDto): void {
    const start = this.mentionStart();
    const input = this.inputRef()?.nativeElement;
    const caret = input?.selectionStart ?? this.text().length;
    if (start === null || start < 0) {
      return;
    }
    const mention = `@${member.userId}`;
    const result = TextUtils.replaceMention(this.text(), start, caret, mention);
    this.text.set(result.text);
    this.clearMention();
    queueMicrotask(() => {
      const el = this.inputRef()?.nativeElement;
      if (el) {
        el.focus();
        el.setSelectionRange(result.caret, result.caret);
      }
    });
  }

  protected submit(): void {
    const value = this.text().trim();
    if (!value) {
      return;
    }
    this.send.emit(value);
    this.text.set('');
    this.clearMention();
  }

  private updateMentionState(): void {
    const input = this.inputRef()?.nativeElement;
    const caret = input?.selectionStart ?? this.text().length;
    const result = TextUtils.getMentionQueryAtCaret(this.text(), caret);
    if (result) {
      this.mentionQuery.set(result.query);
      this.mentionStart.set(result.start);
      this.activeIndex.set(0);
    } else {
      this.clearMention();
    }
  }

  protected clearMention(): void {
    this.mentionQuery.set(null);
    this.mentionStart.set(null);
    this.activeIndex.set(0);
  }
}
