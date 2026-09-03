import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  HostListener,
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
  private readonly editorRef = viewChild<ElementRef<HTMLElement>>('editor');

  readonly channelName = input.required<string>();
  readonly typingUserName = input<string | null>(null);
  readonly send = output<string>();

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

  protected readonly hasContent = signal(false);

  private getPlainText(): string {
    return this.editorRef()?.nativeElement?.textContent ?? '';
  }

  protected onEditorInput(): void {
    this.hasContent.set(this.getPlainText().trim().length > 0);
    this.updateMentionState();
  }

  @HostListener('paste', ['$event'])
  protected onPaste(event: ClipboardEvent): void {
    event.preventDefault();
    const text = event.clipboardData?.getData('text/plain') ?? '';
    document.execCommand('insertText', false, text);
  }

  protected onKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      if (this.showSuggestions()) {
        event.preventDefault();
        this.clearMention();
      }
      return;
    }
    if (event.key === 'Enter') {
      event.preventDefault();
      if (this.showSuggestions()) {
        const member = this.filteredMembers()[this.activeIndex()];
        if (member) {
          this.selectMember(member);
        }
      } else {
        this.submit();
      }
      return;
    }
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
    if (event.key === 'Tab') {
      const member = this.filteredMembers()[this.activeIndex()];
      if (member) {
        event.preventDefault();
        this.selectMember(member);
      }
    }
  }

  protected selectMember(member: WorkspaceMemberDto): void {
    const el = this.editorRef()?.nativeElement;
    if (!el) return;
    const selection = window.getSelection();
    if (!selection || selection.rangeCount === 0) return;

    const range = selection.getRangeAt(0);
    const textNode = range.startContainer;
    if (textNode.nodeType !== Node.TEXT_NODE) return;

    const caret = range.startOffset;
    const start = this.mentionStart();
    if (start === null || start < 0) return;

    const span = document.createElement('span');
    span.className = 'syn-link syn-link--mention';
    span.contentEditable = 'false';
    span.textContent = `@${member.username}`;

    const mentionRange = document.createRange();
    mentionRange.setStart(textNode, start);
    mentionRange.setEnd(textNode, caret);
    mentionRange.deleteContents();
    mentionRange.insertNode(span);

    const space = document.createTextNode('\u00A0');
    span.after(space);
    range.setStartAfter(space);
    range.collapse(true);
    selection.removeAllRanges();
    selection.addRange(range);

    this.clearMention();
  }

  protected submit(): void {
    const value = this.getPlainText()
      .replace(/\u00A0/g, ' ')
      .trim();
    if (!value) {
      return;
    }
    this.send.emit(value);
    this.clearEditor();
    this.clearMention();
  }

  private clearEditor(): void {
    const el = this.editorRef()?.nativeElement;
    if (el) {
      el.textContent = '';
    }
  }

  private updateMentionState(): void {
    const selection = window.getSelection();
    if (!selection || selection.rangeCount === 0) return;

    const range = selection.getRangeAt(0);
    const textNode = range.startContainer;
    if (textNode.nodeType !== Node.TEXT_NODE) return;

    const text = textNode.textContent ?? '';
    const caret = range.startOffset;
    const result = TextUtils.getMentionQueryAtCaret(text, caret);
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
