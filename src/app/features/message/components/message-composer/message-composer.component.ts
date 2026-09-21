import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  HostListener,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ToolbarComponent, ToolbarCommand } from '../../../../shared/components/toolbar';
import { MentionSuggestionsComponent } from '../mention-suggestions/mention-suggestions.component';
import { ComposerAttachmentsComponent } from '../composer-attachments/composer-attachments.component';
import { ReactionPickerComponent } from '../reaction-picker/reaction-picker.component';
import { REACTION_SECTIONS } from '../reaction-picker/reaction-picker.model';
import { AudioRecorderService } from '../../services/audio-recorder.service';
import { MessageStore } from '../../store/message.store';
import { WorkspaceMemberDto } from '../../models/message-dto.model';
import { PendingAttachment } from '../../../../models';
import { FileService, toUploadErrorMessage } from '../../../files/services/file.service';
import { WorkspaceStore } from '../../../workspace/store/workspace.store';
import {
  FileUtils,
  MAX_ATTACHMENTS_PER_MESSAGE,
  MAX_ATTACHMENT_BYTES,
  TextUtils,
} from '../../../../utils';

const FORMAT_MARKERS: Readonly<Record<string, string>> = {
  bold: '**',
  italic: '_',
  strike: '~~',
  code: '`',
};

export interface ComposerSubmit {
  readonly content: string;
  readonly fileItemIds: readonly string[];
}

@Component({
  selector: 'app-message-composer',
  standalone: true,
  changeDetection: ChangeDetectionStrategy.OnPush,
  imports: [
    ToolbarComponent,
    MentionSuggestionsComponent,
    ComposerAttachmentsComponent,
    ReactionPickerComponent,
  ],
  templateUrl: './message-composer.component.html',
  styleUrl: './message-composer.component.scss',
  host: { class: 'composer' },
})
export class MessageComposerComponent {
  private readonly messageStore = inject(MessageStore);
  private readonly workspaceStore = inject(WorkspaceStore);
  private readonly fileService = inject(FileService);
  private readonly recorder = inject(AudioRecorderService);
  private readonly destroyRef = inject(DestroyRef);
  private readonly editorRef = viewChild<ElementRef<HTMLElement>>('editor');
  private readonly fileInputRef = viewChild<ElementRef<HTMLInputElement>>('fileInput');
  private readonly emojiWrapRef = viewChild<ElementRef<HTMLElement>>('emojiWrap');
  private readonly sourceFiles = new Map<string, File>();

  readonly channelName = input.required<string>();
  readonly typingUserName = input<string | null>(null);
  readonly compact = input(false);
  readonly send = output<ComposerSubmit>();

  protected readonly placeholder = computed(() =>
    this.compact() ? 'Responder en el hilo' : `Mensaje a #${this.channelName()}`
  );

  protected readonly attachments = signal<readonly PendingAttachment[]>([]);
  protected readonly attachmentError = signal<string | null>(null);

  protected readonly hasPendingUploads = computed(() =>
    this.attachments().some(a => a.fileItemId === null && a.error === null)
  );

  protected readonly canSubmit = computed(
    () =>
      !this.hasPendingUploads() &&
      (this.hasContent() || this.attachments().some(a => a.fileItemId !== null))
  );

  protected readonly mentionQuery = signal<string | null>(null);
  protected readonly mentionStart = signal<number | null>(null);
  protected readonly activeIndex = signal(0);

  protected readonly formatCommands: (ToolbarCommand | '|')[] = [
    { id: 'bold', glyph: 'B', style: 'bold', label: 'Negrita' },
    { id: 'italic', glyph: 'I', style: 'italic', label: 'Cursiva' },
    { id: 'strike', glyph: 'S', style: 'strike', label: 'Tachado' },
    { id: 'code', glyph: '</>', style: 'code', label: 'Código' },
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
  protected readonly emojiOpen = signal(false);
  protected readonly recording = this.recorder.recording;
  protected readonly recorderSupported = this.recorder.supported;

  protected readonly recordingLabel = computed(() => {
    const total = this.recorder.seconds();
    const minutes = Math.floor(total / 60)
      .toString()
      .padStart(2, '0');
    const seconds = (total % 60).toString().padStart(2, '0');
    return `${minutes}:${seconds}`;
  });
  protected readonly reactionSections = REACTION_SECTIONS;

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

  protected applyFormat(commandId: string): void {
    const marker = FORMAT_MARKERS[commandId];
    const el = this.editorRef()?.nativeElement;
    if (!marker || !el) return;

    el.focus();
    const selection = window.getSelection();
    const range = selection && selection.rangeCount > 0 ? selection.getRangeAt(0) : null;
    if (!range || !el.contains(range.startContainer)) {
      const caret = document.createRange();
      caret.selectNodeContents(el);
      caret.collapse(false);
      selection?.removeAllRanges();
      selection?.addRange(caret);
    }

    const selected = window.getSelection()?.toString() ?? '';
    document.execCommand('insertText', false, `${marker}${selected}${marker}`);

    if (!selected) {
      this.moveCaretBack(marker.length);
    }
    this.onEditorInput();
  }

  private moveCaretBack(offset: number): void {
    const selection = window.getSelection();
    const range = selection && selection.rangeCount > 0 ? selection.getRangeAt(0) : null;
    if (!range || range.startContainer.nodeType !== Node.TEXT_NODE) return;
    range.setStart(range.startContainer, Math.max(0, range.startOffset - offset));
    range.collapse(true);
    selection?.removeAllRanges();
    selection?.addRange(range);
  }

  protected toggleEmoji(): void {
    this.emojiOpen.update(open => !open);
  }

  protected insertEmoji(emoji: string): void {
    this.emojiOpen.set(false);
    const el = this.editorRef()?.nativeElement;
    if (!el) return;

    const node = document.createTextNode(emoji);
    const selection = window.getSelection();
    const current =
      selection && selection.rangeCount > 0 ? selection.getRangeAt(0) : null;

    if (current && el.contains(current.startContainer)) {
      current.deleteContents();
      current.insertNode(node);
    } else {
      el.appendChild(node);
    }

    el.focus();
    const caret = document.createRange();
    caret.setStartAfter(node);
    caret.collapse(true);
    selection?.removeAllRanges();
    selection?.addRange(caret);

    this.onEditorInput();
  }

  @HostListener('document:click', ['$event'])
  protected onDocumentClick(event: MouseEvent): void {
    if (!this.emojiOpen()) return;
    const wrap = this.emojiWrapRef()?.nativeElement;
    if (wrap && !wrap.contains(event.target as Node)) {
      this.emojiOpen.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  protected onEscape(): void {
    this.emojiOpen.set(false);
  }

  protected async toggleRecording(): Promise<void> {
    if (this.recording()) {
      const file = await this.recorder.stop();
      if (file) {
        this.enqueue([file]);
      }
      return;
    }
    try {
      this.attachmentError.set(null);
      await this.recorder.start();
    } catch {
      this.attachmentError.set('No se pudo acceder al micrófono. Revisá los permisos del navegador.');
    }
  }

  protected cancelRecording(): void {
    this.recorder.cancel();
  }

  protected openFilePicker(): void {
    this.fileInputRef()?.nativeElement.click();
  }

  protected onFilesSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const picked = Array.from(input.files ?? []);
    input.value = '';
    if (picked.length) {
      this.enqueue(picked);
    }
  }

  @HostListener('drop', ['$event'])
  protected onDrop(event: DragEvent): void {
    const dropped = Array.from(event.dataTransfer?.files ?? []);
    if (!dropped.length) {
      return;
    }
    event.preventDefault();
    this.enqueue(dropped);
  }

  @HostListener('dragover', ['$event'])
  protected onDragOver(event: DragEvent): void {
    if (event.dataTransfer?.types.includes('Files')) {
      event.preventDefault();
    }
  }

  protected removeAttachment(localId: string): void {
    const target = this.attachments().find(a => a.localId === localId);
    if (target?.previewUrl) {
      URL.revokeObjectURL(target.previewUrl);
    }
    if (target?.fileItemId) {
      this.fileService
        .delete(target.fileItemId)
        .pipe(takeUntilDestroyed(this.destroyRef))
        .subscribe({ error: () => undefined });
    }
    this.sourceFiles.delete(localId);
    this.attachments.update(list => list.filter(a => a.localId !== localId));
    this.attachmentError.set(null);
  }

  protected retryAttachment(localId: string): void {
    const file = this.sourceFiles.get(localId);
    if (!file) {
      return;
    }
    this.patchAttachment(localId, { percent: 0, error: null });
    this.startUpload(localId, file);
  }

  private enqueue(files: readonly File[]): void {
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
    if (!workspaceId) {
      this.attachmentError.set('Seleccioná un workspace antes de adjuntar archivos.');
      return;
    }

    const room = MAX_ATTACHMENTS_PER_MESSAGE - this.attachments().length;
    if (room <= 0) {
      this.attachmentError.set(`Máximo ${MAX_ATTACHMENTS_PER_MESSAGE} archivos por mensaje.`);
      return;
    }

    const accepted = files.slice(0, room).filter(file => {
      if (file.size > MAX_ATTACHMENT_BYTES) {
        this.attachmentError.set(
          `${file.name} supera el límite de ${FileUtils.formatSize(MAX_ATTACHMENT_BYTES)}.`
        );
        return false;
      }
      return true;
    });

    if (files.length > room) {
      this.attachmentError.set(`Máximo ${MAX_ATTACHMENTS_PER_MESSAGE} archivos por mensaje.`);
    } else if (accepted.length === files.length) {
      this.attachmentError.set(null);
    }

    for (const file of accepted) {
      const localId = FileUtils.localId();
      this.sourceFiles.set(localId, file);
      this.attachments.update(list => [
        ...list,
        {
          localId,
          name: file.name,
          size: file.size,
          mimeType: file.type,
          percent: 0,
          fileItemId: null,
          error: null,
          previewUrl: FileUtils.isImage(file.type) ? URL.createObjectURL(file) : null,
        },
      ]);
      this.startUpload(localId, file);
    }
  }

  private startUpload(localId: string, file: File): void {
    const workspaceId = this.workspaceStore.selectedWorkspace()?.id;
    if (!workspaceId) {
      return;
    }
    this.fileService
      .upload(workspaceId, file)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: progress =>
          this.patchAttachment(localId, {
            percent: progress.percent,
            fileItemId: progress.item?.id ?? null,
          }),
        error: (error: unknown) =>
          this.patchAttachment(localId, { error: toUploadErrorMessage(error) }),
      });
  }

  private patchAttachment(localId: string, patch: Partial<PendingAttachment>): void {
    this.attachments.update(list =>
      list.map(a => (a.localId === localId ? { ...a, ...patch } : a))
    );
  }

  private clearAttachments(): void {
    for (const attachment of this.attachments()) {
      if (attachment.previewUrl) {
        URL.revokeObjectURL(attachment.previewUrl);
      }
    }
    this.sourceFiles.clear();
    this.attachments.set([]);
    this.attachmentError.set(null);
  }

  protected submit(): void {
    if (!this.canSubmit()) {
      return;
    }
    const value = this.getPlainText()
      .replace(/\u00A0/g, ' ')
      .trim();
    const fileItemIds = this.attachments()
      .map(a => a.fileItemId)
      .filter((id): id is string => id !== null);

    if (!value && !fileItemIds.length) {
      return;
    }

    this.send.emit({ content: value, fileItemIds });
    this.clearEditor();
    this.clearAttachments();
    this.clearMention();
    this.hasContent.set(false);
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
